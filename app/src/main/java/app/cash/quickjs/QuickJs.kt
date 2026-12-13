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

// 8SIX -->

/**
 * Compatibility layer for extensions built against `app.cash.quickjs.QuickJs` (the zhanghai quickjs-java fork the app
 * shipped before). The app now runs JavaScript on quickjs-kt, which also powers the novel plugins; both libraries ship
 * a `libquickjs.so`, so only one can be in the APK. This class keeps the old public API and behavior:
 *
 * - every call is synchronous and runs on this instance's own thread (QuickJS is single-threaded);
 * - numbers come back as `Integer` when they are whole and fit, otherwise as `Double`, like before;
 * - [set] exposes a Java interface object to JavaScript, [get] returns a Java proxy over a JavaScript object;
 * - errors are thrown as [QuickJsException] with the JavaScript stack.
 */
class QuickJs private constructor() : Closeable {
    @Volatile
    private var jsThread: Thread? = null

    private val executor: ExecutorService =
        Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "QuickJs").also { jsThread = it } }
    private val dispatcher: CoroutineDispatcher = executor.asCoroutineDispatcher()

    @Volatile
    private var closed = false

    private val engine: Engine = call { Engine.create(dispatcher) }

    /** Evaluates [script] and returns its result as a Java primitive wrapper, a String, or null. */
    fun evaluate(
        script: String,
        fileName: String,
    ): Any? = call { normalize(engine.evaluate<Any?>(script, fileName, false)) }

    fun evaluate(script: String): Any? = evaluate(script, "?")

    /** Compiles [sourceCode] to QuickJS bytecode that [execute] can run later. */
    fun compile(
        sourceCode: String,
        fileName: String,
    ): ByteArray = call { engine.compile(sourceCode, fileName, false) }

    fun execute(bytecode: ByteArray): Any? = call { normalize(engine.evaluate<Any?>(bytecode)) }

    /** Exposes the methods of [type], an interface, implemented by [obj] as a global JavaScript object [name]. */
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
                    val converted = Array(args.size) { convert(args[it], method.parameterTypes[it]) }
                    return method.invoke(obj, *converted)
                }
            }
        call { engine.defineBinding(name, binding) }
    }

    /** A Java object of [type] whose method calls run the methods of the global JavaScript object [name]. */
    @Suppress("UNCHECKED_CAST")
    fun <T> get(
        name: String,
        type: Class<T>,
    ): T {
        require(type.isInterface) { "Only interfaces can be proxied. Received: $type" }
        val target = "globalThis[" + quote(name) + "]"
        val exists = evaluate("typeof $target === 'object' && $target !== null") == true
        require(exists) { "A global JavaScript object called $name was not found" }
        return Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { proxy, method: Method, args ->
            if (method.declaringClass == Any::class.java) {
                return@newProxyInstance when (method.name) {
                    "equals" -> proxy === args?.getOrNull(0)
                    "hashCode" -> System.identityHashCode(proxy)
                    else -> "QuickJs proxy for $name"
                }
            }
            val arguments = (args ?: emptyArray()).joinToString(",") { toJsLiteral(it) }
            val result = evaluate(target + "[" + quote(method.name) + "](" + arguments + ")")
            convert(result, method.returnType)
        } as T
    }

    override fun close() {
        if (closed) return
        closed = true
        runCatching { onJsThread { engine.close() } }
        executor.shutdown()
    }

    private fun <R> call(block: suspend () -> R): R {
        check(!closed) { "QuickJs instance was closed" }
        return onJsThread {
            try {
                block()
            } catch (e: EngineException) {
                throw QuickJsException(e.message, e.stack)
            }
        }
    }

    /** Runs [block] on this instance's thread; a bound Java method calling back into the engine is already there. */
    private fun <R> onJsThread(block: suspend () -> R): R =
        if (Thread.currentThread() === jsThread) {
            runBlocking { block() }
        } else {
            runBlocking(dispatcher) { block() }
        }

    companion object {
        @JvmStatic
        fun create(): QuickJs = QuickJs()

        /** Numbers as the old library returned them: whole values that fit an Int as Integer, others as Double. */
        internal fun normalize(value: Any?): Any? =
            when (value) {
                is Long -> if (value in Int.MIN_VALUE..Int.MAX_VALUE) value.toInt() else value.toDouble()
                is Float -> value.toDouble()
                is Short -> value.toInt()
                is Byte -> value.toInt()
                else -> value
            }

        /** A JavaScript string literal for [text]: quotes, backslashes, control and line separator characters escaped. */
        internal fun quote(text: String): String =
            buildString(text.length + 2) {
                append('"')
                for (c in text) {
                    when (c) {
                        '"' -> append("\\\"")
                        '\\' -> append("\\\\")
                        '\n' -> append("\\n")
                        '\r' -> append("\\r")
                        '\t' -> append("\\t")
                        '\u2028', '\u2029' -> append("\\u").append(c.code.toString(16))
                        else -> if (c < ' ') append("\\u").append(c.code.toString(16).padStart(4, '0')) else append(c)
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

        internal fun convert(
            value: Any?,
            type: Class<*>,
        ): Any? {
            val number = value as? Number
            return when (type) {
                Void.TYPE, Void::class.java -> null
                Integer.TYPE -> number?.toInt() ?: 0
                Integer::class.java -> number?.toInt()
                java.lang.Long.TYPE -> number?.toLong() ?: 0L
                java.lang.Long::class.java -> number?.toLong()
                java.lang.Double.TYPE -> number?.toDouble() ?: 0.0
                java.lang.Double::class.java -> number?.toDouble()
                java.lang.Float.TYPE -> number?.toFloat() ?: 0f
                java.lang.Float::class.java -> number?.toFloat()
                java.lang.Short.TYPE -> number?.toShort() ?: 0.toShort()
                java.lang.Short::class.java -> number?.toShort()
                java.lang.Byte.TYPE -> number?.toByte() ?: 0.toByte()
                java.lang.Byte::class.java -> number?.toByte()
                java.lang.Boolean.TYPE -> value as? Boolean ?: false
                java.lang.Boolean::class.java -> value as? Boolean
                String::class.java -> value?.toString()
                else -> normalize(value)
            }
        }
    }
}
// 8SIX <--
