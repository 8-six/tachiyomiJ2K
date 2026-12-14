package eu.kanade.tachiyomi.novel.runtime

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.define
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.Closeable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

// 8SIX -->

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
    /** How long the last start took, per step, for the logs. */
    var timings: String = ""
        internal set

    lateinit var meta: NovelPluginMeta
        private set

    private val mutex = Mutex()

    @Volatile
    var lastUsedMillis: Long = System.currentTimeMillis()
        private set

    @Volatile
    var isClosed = false
        private set

    /** Calls `plugin[method](...args)` and returns its result as JSON. Plugin errors become [NovelPluginException]. */
    suspend fun call(
        method: String,
        args: JsonArray,
        timeoutMillis: Long = CALL_TIMEOUT_MILLIS,
    ): JsonElement {
        val envelope =
            evaluate(
                "await __lnr.call(" + JsonPrimitive(method) + "," + JsonPrimitive(args.toString()) + ")",
                timeoutMillis,
            ) as String
        val result = novelJson.parseToJsonElement(envelope).jsonObject
        if (result["ok"]?.jsonPrimitive?.booleanOrNull == true) return result["value"] ?: JsonNull
        val error = result["error"]?.jsonObject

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
    ): Any? =
        mutex.withLock {
            check(!isClosed) { "The context of $pluginId is closed" }
            lastUsedMillis = System.currentTimeMillis()
            try {
                withTimeout(timeoutMillis) {
                    withContext(dispatcher) { js.evaluate<Any?>(script, "call.js", false) }
                }
            } finally {
                lastUsedMillis = System.currentTimeMillis()
            }
        }

    /** Bytes of the JavaScript heap in use, for the memory budget and tests. */
    val memoryUsedBytes: Long
        get() = js.memoryUsage.memoryUsedSize

    override fun close() {
        if (isClosed) return
        isClosed = true
        host.cancelAllSleeps()
        executor.execute { runCatching { js.close() } }
        executor.shutdown()
    }

    companion object {
        const val MEMORY_LIMIT_BYTES = 48L shl 20
        const val MAX_STACK_BYTES = 2L shl 20
        private const val THREAD_STACK_BYTES = 8L shl 20
        const val CALL_TIMEOUT_MILLIS = 60_000L
        private const val LOAD_TIMEOUT_MILLIS = 20_000L

        /**
         * Starts a context: the runtime, then the plugin, both from bytecode when [bytecode] has it.
         * Throws [NovelPluginException] when the plugin does not load.
         */
        suspend fun create(
            pluginId: String,
            pluginCode: String,
            host: NovelJsHost,
            bytecode: NovelBytecodeCache,
        ): NovelJsContext {
            warmUpTypeConversion()
            val executor =
                Executors.newSingleThreadExecutor { runnable ->
                    Thread(null, runnable, "NovelJs-$pluginId", THREAD_STACK_BYTES).apply { isDaemon = true }
                }
            val dispatcher = executor.asCoroutineDispatcher()
            val js = withContext(dispatcher) { QuickJs.create(dispatcher) }
            val context = NovelJsContext(pluginId, js, host, executor, dispatcher)
            try {
                withTimeout(LOAD_TIMEOUT_MILLIS) {
                    withContext(dispatcher) {
                        js.memoryLimit = MEMORY_LIMIT_BYTES
                        js.maxStackSize = MAX_STACK_BYTES
                        js.evaluationTimeoutMillis = CALL_TIMEOUT_MILLIS
                        host.install(js)
                        val start = System.nanoTime()
                        val runtime = bytecode.runtime(js)
                        val read = System.nanoTime()
                        js.evaluate<Any?>(runtime)
                        val ran = System.nanoTime()
                        js.evaluate<Any?>(bytecode.plugin(js, pluginId, pluginCode))
                        context.timings =
                            "runtime read %d ms, run %d ms; plugin %d ms".format(
                                (read - start) / MILLIS,
                                (ran - read) / MILLIS,
                                (System.nanoTime() - ran) / MILLIS,
                            )
                    }
                }
                val meta = novelJson.decodeFromString(NovelPluginMeta.serializer(), context.evaluate("__lnr.meta()") as String)
                context.meta = meta
                if (meta.site.isNotBlank()) host.site = meta.site
                return context
            } catch (e: Throwable) {
                context.close()
                if (e is NovelPluginException) throw e
                throw NovelPluginException("$pluginId could not be loaded: ${e.message}", cause = e)
            }
        }

        private const val MILLIS = 1_000_000L

        private val warmedUp = AtomicBoolean(false)

        /**
         * quickjs-kt converts the first value a host function returns through kotlin-reflect, whose one-time start costs
         * about 300 ms on a phone. Done once per process on another thread, it overlaps with loading the runtime.
         */
        fun warmUpTypeConversion() {
            if (!warmedUp.compareAndSet(false, true)) return
            thread(name = "NovelJs-warmup", isDaemon = true) {
                runCatching {
                    runBlocking {
                        QuickJs.create(Dispatchers.Unconfined).use { js ->
                            js.define("probe") { function("call") { _ -> null } }
                            js.evaluate<Any?>("probe.call()")
                        }
                    }
                }
            }
        }

        /** The script that loads a plugin's CommonJS code into the runtime. */
        fun wrapPlugin(code: String) = "__lnr.load(function (require, module, exports) {\n$code\n});"
    }
}
// 8SIX <--
