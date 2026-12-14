package eu.kanade.tachiyomi.novel.plugins

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.QuickJsException
import com.dokar.quickjs.binding.define
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import java.io.Closeable
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/**
 * One LNReader plugin loaded in its own QuickJS context. QuickJS is single-threaded: the context runs on its own
 * thread and calls are serialized. Memory and time are capped, so a broken plugin cannot take the app down.
 */
class NovelJsContext private constructor(
    val pluginId: String,
    private val js: QuickJs,
    private val host: NovelJsHost,
    private val executor: ExecutorService,
    private val dispatcher: CoroutineDispatcher,
) : Closeable {
    private val mutex = Mutex()
    private val closed = AtomicBoolean(false)
    private var loadedMeta: NovelPluginMeta? = null

    /** How long the last start took, per step, for the logs. */
    var timings: String = ""
        internal set

    /** Bytes of the JavaScript heap in use, for the memory budget and tests. */
    val memoryUsedBytes: Long
        get() = js.memoryUsage.memoryUsedSize

    val meta: NovelPluginMeta
        get() = checkNotNull(loadedMeta) { "The metadata of $pluginId is not loaded" }

    @Volatile
    var lastUsedMillis: Long = System.currentTimeMillis()
        private set

    val isClosed: Boolean
        get() = closed.get()

    /** Runs `plugin[method](...args)` and returns its result as JSON. Plugin errors become [NovelPluginException]. */
    suspend fun call(
        method: String,
        args: JsonArray,
        timeoutMillis: Long = CALL_TIMEOUT_MILLIS,
    ): JsonElement {
        require(timeoutMillis > 0) { "timeoutMillis must be > 0, was $timeoutMillis" }
        val text = callEnvelope(method, args, timeoutMillis)
        val result = parseEnvelope(text, method)

        if ((result["ok"] as? JsonPrimitive)?.booleanOrNull == true) return result["value"] ?: JsonNull
        throwPluginError(result["error"] as? JsonObject, method)
    }

    private suspend fun callEnvelope(
        method: String,
        args: JsonArray,
        timeoutMillis: Long,
    ): String {
        val script = "await __lnr.call(${JsonPrimitive(method)},${JsonPrimitive(args.toString())})"

        return try {
            evaluate(script = script, timeoutMillis = timeoutMillis) as? String
                ?: invalidResponse(method, "returned an invalid response")
        } catch (e: TimeoutCancellationException) {
            timeoutFailure(method, timeoutMillis, e)
        } catch (e: QuickJsException) {
            jsFailure(method, e)
        }
    }

    private fun parseEnvelope(
        text: String,
        method: String,
    ): JsonObject {
        if (text.length > MAX_RESULT_CHARS) invalidResponse(method, "returned too much data")

        return try {
            novelJson.parseToJsonElement(text) as? JsonObject
        } catch (_: SerializationException) {
            null
        } ?: invalidResponse(method, "returned an invalid response")
    }

    private fun invalidResponse(
        method: String,
        detail: String,
    ): Nothing = throw NovelPluginException("$pluginId: $method $detail")

    private fun timeoutFailure(
        method: String,
        timeoutMillis: Long,
        cause: Throwable,
    ): Nothing = throw NovelPluginException("$pluginId: $method timed out after $timeoutMillis ms", cause = cause)

    private fun jsFailure(
        method: String,
        cause: QuickJsException,
    ): Nothing =
        throw NovelPluginException(
            "$pluginId: $method failed: ${cause.message ?: "JavaScript error"}",
            cause = cause,
        )

    private fun throwPluginError(
        error: JsonObject?,
        method: String,
    ): Nothing {
        fun field(name: String) = (error?.get(name) as? JsonPrimitive)?.contentOrNull

        throw NovelPluginException(
            message = field("message")?.takeIf { it.isNotBlank() } ?: "$pluginId: $method failed",
            code = field("code"),
            status = (error?.get("status") as? JsonPrimitive)?.intOrNull,
            url = field("url"),
            jsStack = field("stack"),
        )
    }

    /** Runs [script] in this context. For the app's own scripts only: plugins are called through [call]. */
    suspend fun evaluate(
        script: String,
        timeoutMillis: Long = CALL_TIMEOUT_MILLIS,
    ): Any? {
        require(timeoutMillis > 0) { "timeoutMillis must be > 0, was $timeoutMillis" }

        return mutex.withLock {
            check(!isClosed) { "The context of $pluginId is closed" }
            lastUsedMillis = System.currentTimeMillis()

            try {
                withTimeout(timeoutMillis) { evaluateCancellingFetches(script) }
            } finally {
                lastUsedMillis = System.currentTimeMillis()
            }
        }
    }

    // withTimeout cannot end a call that blocks the context thread in a socket read, so the timeout cancels the HTTP
    // calls itself. The watcher is unconfined: its thread is the timer's, not the blocked one.
    @Suppress("InjectDispatcher")
    private suspend fun evaluateCancellingFetches(script: String): Any? =
        coroutineScope {
            val isDone = AtomicBoolean(false)
            val watcher =
                launch(Dispatchers.Unconfined, CoroutineStart.UNDISPATCHED) {
                    try {
                        awaitCancellation()
                    } finally {
                        if (!isDone.get()) host.cancelFetches()
                    }
                }

            try {
                withContext(dispatcher) { js.evaluate<Any?>(script) }
            } finally {
                isDone.set(true)
                watcher.cancel()
            }
        }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        host.cancelAllSleeps()
        host.cancelFetches()
        executor.execute {
            try {
                js.close()
            } catch (_: IllegalStateException) {
                // Closing an already torn down runtime is harmless.
            }
        }

        executor.shutdown()
    }

    companion object {
        const val MEMORY_LIMIT_BYTES = 48L shl 20
        const val MAX_STACK_BYTES = 2L shl 20
        const val CALL_TIMEOUT_MILLIS = 60_000L
        private const val LOAD_TIMEOUT_MILLIS = 20_000L
        private const val THREAD_STACK_BYTES = 8L shl 20
        private const val NANOS_PER_MILLI = 1_000_000L
        private const val MAX_PLUGIN_ID_CHARS = 256
        private const val MAX_PLUGIN_CODE_CHARS = 4 shl 20
        private const val MAX_RESULT_CHARS = 8 shl 20

        private val warmedUp = AtomicBoolean(false)

        // The context owns the dispatcher and QuickJs; close()/closeAfterFailure() free them. Any load failure becomes
        // NovelPluginException.

        /**
         * Starts a context: the runtime, then the plugin, both from bytecode when [bytecode] has it.
         * Throws [NovelPluginException] when the plugin does not load.
         */
        @Suppress("MissingUseCall", "TooGenericExceptionCaught")
        suspend fun create(
            pluginId: String,
            pluginCode: String,
            host: NovelJsHost,
            bytecode: NovelBytecodeCache,
        ): NovelJsContext {
            require(pluginId.isNotBlank() && pluginId.length <= MAX_PLUGIN_ID_CHARS) { "Invalid plugin id" }
            require(pluginCode.length <= MAX_PLUGIN_CODE_CHARS) { "Plugin code too large: ${pluginCode.length} chars" }
            warmUpTypeConversion()
            val executor =
                Executors.newSingleThreadExecutor { runnable ->
                    Thread(null, runnable, "NovelJs-$pluginId", THREAD_STACK_BYTES).apply { isDaemon = true }
                }

            val dispatcher = executor.asCoroutineDispatcher()
            var context: NovelJsContext? = null
            var isLoaded = false

            try {
                val js = withContext(dispatcher) { QuickJs.create(dispatcher) }
                val created =
                    NovelJsContext(
                        pluginId = pluginId,
                        js = js,
                        host = host,
                        executor = executor,
                        dispatcher = dispatcher,
                    )

                context = created
                val isCompleted =
                    withTimeoutOrNull(LOAD_TIMEOUT_MILLIS) {
                        withContext(dispatcher) {
                            installRuntime(
                                js = js,
                                host = host,
                                bytecode = bytecode,
                                pluginCode = pluginCode,
                                context = created,
                            )
                            true
                        }
                    }

                if (isCompleted != true) loadTimeout(pluginId)
                val meta = created.meta

                if (meta.site.isNotBlank()) host.site = meta.site
                isLoaded = true

                return created
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw loadFailure(pluginId, e)
            } finally {
                if (!isLoaded) closeAfterFailure(context, dispatcher)
            }
        }

        private suspend fun installRuntime(
            js: QuickJs,
            host: NovelJsHost,
            bytecode: NovelBytecodeCache,
            pluginCode: String,
            context: NovelJsContext,
        ) {
            js.memoryLimit = MEMORY_LIMIT_BYTES
            js.maxStackSize = MAX_STACK_BYTES
            js.evaluationTimeoutMillis = LOAD_TIMEOUT_MILLIS
            host.install(js)
            val start = System.nanoTime()
            val runtime = bytecode.runtime(js)
            val read = System.nanoTime()

            js.evaluate<Any?>(runtime)
            val ran = System.nanoTime()

            js.evaluate<Any?>(bytecode.plugin(js = js, pluginId = context.pluginId, code = pluginCode))
            context.timings =
                "runtime read %d ms, run %d ms; plugin %d ms".format(
                    Locale.ROOT,
                    (read - start) / NANOS_PER_MILLI,
                    (ran - read) / NANOS_PER_MILLI,
                    (System.nanoTime() - ran) / NANOS_PER_MILLI,
                )
            val metaJson = js.evaluate<String>("__lnr.meta()")

            context.loadedMeta = novelJson.decodeFromString(NovelPluginMeta.serializer(), metaJson)
            js.evaluationTimeoutMillis = CALL_TIMEOUT_MILLIS
        }

        private fun loadTimeout(pluginId: String): Nothing =
            throw NovelPluginException("$pluginId took too long to load")

        private fun loadFailure(
            pluginId: String,
            error: Exception,
        ): NovelPluginException =
            error as? NovelPluginException
                ?: NovelPluginException(
                    "$pluginId could not be loaded: ${error.message ?: error::class.simpleName}",
                    cause = error,
                )

        private fun closeAfterFailure(
            context: NovelJsContext?,
            dispatcher: ExecutorCoroutineDispatcher,
        ) {
            if (context != null) context.close() else dispatcher.close()
        }

        /**
         * quickjs-kt converts the first value a host function returns through kotlin-reflect, whose one-time start
         * costs about 300 ms on a phone. Done once per process on another thread, it overlaps with loading the runtime.
         */
        fun warmUpTypeConversion() {
            if (!warmedUp.compareAndSet(false, true)) return
            thread(name = "NovelJs-warmup", isDaemon = true) {
                val executor =
                    Executors.newSingleThreadExecutor { runnable ->
                        Thread(runnable, "NovelJs-warmup-worker").apply { isDaemon = true }
                    }

                executor.asCoroutineDispatcher().use { dispatcher ->
                    try {
                        runBlocking(dispatcher) {
                            QuickJs.create(dispatcher).use { js ->
                                js.define("probe") { function("call") { _ -> null } }
                                js.evaluate<Any?>("probe.call()")
                            }
                        }
                    } catch (_: Exception) {
                        // The warmup is an optimization; a failed warmup only costs latency later.
                    }
                }
            }
        }

        /** The script that loads a plugin's CommonJS code into the runtime. */
        fun wrapPlugin(code: String): String = "__lnr.load(function (require, module, exports) {\n$code\n});"
    }
}
