package app.cash.quickjs

import com.dokar.quickjs.binding.JsFunction
import com.dokar.quickjs.binding.JsProperty
import com.dokar.quickjs.binding.ObjectBinding
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import java.io.Closeable
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import com.dokar.quickjs.QuickJs as Engine
import com.dokar.quickjs.QuickJsException as EngineException

/**
 * Compatibility layer for extensions built against `app.cash.quickjs.QuickJs`.
 * Every call is synchronous and serialized on this instance's own thread.
 */
@Suppress("RunBlocking") // The extension API is synchronous.
class QuickJs private constructor() : Closeable {
    @Volatile
    private var jsThread: Thread? = null

    private val executor: ExecutorService =
        Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "QuickJs").also { jsThread = it } }

    private val dispatcher: CoroutineDispatcher = executor.asCoroutineDispatcher()

    @Volatile
    private var isClosed = false

    @Suppress("MissingUseCall") // The engine lives for this instance and closes in close().
    private val engine: Engine = call { Engine.create(dispatcher) }

    fun evaluate(
        script: String,
        fileName: String,
    ): Any? = call { normalize(engine.evaluate<Any?>(code = script, filename = fileName, asModule = false)) }

    fun evaluate(script: String): Any? = evaluate(script, "?")

    fun compile(
        sourceCode: String,
        fileName: String,
    ): ByteArray = call { engine.compile(code = sourceCode, filename = fileName, asModule = false) }

    fun execute(bytecode: ByteArray): Any? = call { normalize(engine.evaluate<Any?>(bytecode = bytecode)) }

    fun <T> set(
        name: String,
        type: Class<T>,
        obj: T,
    ) {
        require(type.isInterface) { "Only interfaces can be bound. Received: $type" }
        val methods = type.methods.groupBy { it.name }
        val binding =
            object : ObjectBinding {
                override val properties: List<JsProperty> = emptyList()
                override val functions: List<JsFunction> = methods.keys.map { JsFunction(it, false) }

                override fun getter(name: String): Any? = null

                override fun setter(
                    name: String,
                    value: Any?,
                ) = Unit

                override fun invoke(
                    name: String,
                    args: Array<Any?>,
                ): Any? {
                    val method =
                        methods[name]?.firstOrNull { it.parameterCount == args.size }
                            ?: throw QuickJsException("No method $name with ${args.size} arguments on $type")
                    val converted = Array(args.size) { convert(value = args[it], type = method.parameterTypes[it]) }

                    @Suppress("SpreadOperator") // Reflection requires passing the arguments as an array.
                    return method.invoke(obj, *converted)
                }
            }

        call { engine.defineBinding(name, binding) }
    }

    @Suppress("UNCHECKED_CAST")
    fun <T> get(
        name: String,
        type: Class<T>,
    ): T {
        require(type.isInterface) { "Only interfaces can be proxied. Received: $type" }
        val target = "globalThis[" + quote(name) + "]"
        val hasGlobalObject = evaluate("typeof $target === 'object' && $target !== null") == true

        require(hasGlobalObject) { "A global JavaScript object called $name was not found" }

        return Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { proxy, method: Method, args ->
            if (method.declaringClass == Any::class.java) {
                when (method.name) {
                    "equals" -> proxy === args?.getOrNull(0)
                    "hashCode" -> System.identityHashCode(proxy)
                    else -> "QuickJs proxy for $name"
                }
            } else {
                val arguments = (args ?: emptyArray()).joinToString(",") { toJsLiteral(it) }
                val result = evaluate(target + "[" + quote(method.name) + "](" + arguments + ")")

                convert(value = result, type = method.returnType)
            }
        } as T
    }

    @Suppress("SwallowedException") // Cancellation during close is an expected shutdown path.
    override fun close() {
        if (isClosed) return
        isClosed = true

        try {
            onJsThread { engine.close() }
        } catch (_: EngineException) {
        }

        executor.shutdown()
    }

    private fun <R> call(block: suspend () -> R): R {
        check(!isClosed) { "QuickJs instance was closed" }

        return onJsThread {
            try {
                block()
            } catch (e: EngineException) {
                throw QuickJsException(detailMessage = e.message, jsStackTrace = e.stack).apply { initCause(e) }
            }
        }
    }

    private fun <R> onJsThread(block: suspend () -> R): R =
        if (Thread.currentThread() === jsThread) {
            runBlocking { block() }
        } else {
            runBlocking(dispatcher) { block() }
        }

    companion object {
        private const val HEX_RADIX = 16
        private const val UNICODE_ESCAPE_LENGTH = 4

        @JvmStatic
        fun create(): QuickJs = QuickJs()

        internal fun normalize(value: Any?): Any? =
            when (value) {
                is Long -> if (value in Int.MIN_VALUE..Int.MAX_VALUE) value.toInt() else value.toDouble()
                is Float -> value.toDouble()
                is Short -> value.toInt()
                is Byte -> value.toInt()
                else -> value
            }

        internal fun quote(text: String): String =
            buildString(text.length + 2) {
                append('"')

                for (c in text) {
                    when (c) {
                        '"' -> {
                            append("\\\"")
                        }

                        '\\' -> {
                            append("\\\\")
                        }

                        '\n' -> {
                            append("\\n")
                        }

                        '\r' -> {
                            append("\\r")
                        }

                        '\t' -> {
                            append("\\t")
                        }

                        '\u2028', '\u2029' -> {
                            append("\\u").append(c.code.toString(HEX_RADIX))
                        }

                        else -> {
                            if (c < ' ') {
                                append("\\u")
                                    .append(c.code.toString(HEX_RADIX).padStart(UNICODE_ESCAPE_LENGTH, '0'))
                            } else {
                                append(c)
                            }
                        }
                    }
                }

                append('"')
            }

        internal fun toJsLiteral(value: Any?): String =
            when (value) {
                null -> "null"
                is Boolean, is Int, is Long, is Short, is Byte -> value.toString()
                is Double -> if (value.isFinite()) value.toString() else "NaN"
                is Float -> if (value.isFinite()) value.toString() else "NaN"
                else -> quote(value.toString())
            }

        @Suppress("CyclomaticComplexMethod") // The table maps every primitive and boxed type from the legacy bridge.
        internal fun convert(
            value: Any?,
            type: Class<*>,
        ): Any? {
            val number = value as? Number

            return when (type) {
                Void.TYPE, Void::class.java -> null
                Int::class.java -> number?.toInt() ?: 0
                Int::class.javaObjectType -> number?.toInt()
                Long::class.java -> number?.toLong() ?: 0L
                Long::class.javaObjectType -> number?.toLong()
                Double::class.java -> number?.toDouble() ?: 0.0
                Double::class.javaObjectType -> number?.toDouble()
                Float::class.java -> number?.toFloat() ?: 0f
                Float::class.javaObjectType -> number?.toFloat()
                Short::class.java -> number?.toShort() ?: 0.toShort()
                Short::class.javaObjectType -> number?.toShort()
                Byte::class.java -> number?.toByte() ?: 0.toByte()
                Byte::class.javaObjectType -> number?.toByte()
                Boolean::class.java -> value as? Boolean ?: false
                Boolean::class.javaObjectType -> value as? Boolean
                String::class.java -> value?.toString()
                else -> normalize(value)
            }
        }
    }
}
