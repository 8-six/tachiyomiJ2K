package eu.kanade.tachiyomi.novel.runtime

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.JsObject
import com.dokar.quickjs.binding.define
import com.dokar.quickjs.binding.toJsObject
import eu.kanade.tachiyomi.network.await
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import okhttp3.internal.http.HttpMethod
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.charset.Charset
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap

// 8SIX -->

/** Loads a page in a hidden WebView (after any site check) and returns `{"ok": Boolean, "html": String}` as JSON. */
fun interface NovelWebviewFetcher {
    suspend fun fetch(
        url: String,
        site: String,
        optionsJson: String,
    ): String

    companion object {
        val Unavailable = NovelWebviewFetcher { _, _, _ -> """{"ok":false,"html":""}""" }
    }
}

fun interface NovelLogger {
    fun log(
        pluginId: String,
        level: String,
        message: String,
    )
}

/**
 * The native side of the runtime, exposed to JavaScript as `__host` (see scripts/novel-runtime/src/polyfills.js).
 * Network goes through the app's [client] (cookies, DNS over HTTPS, User-Agent, Cloudflare), bodies cross as bytes,
 * text is decoded with Java charsets, timers really wait.
 */
@OptIn(ExperimentalUnsignedTypes::class)
class NovelJsHost(
    private val pluginId: String,
    private val client: OkHttpClient,
    private val storage: NovelPluginStorage,
    private val webview: NovelWebviewFetcher = NovelWebviewFetcher.Unavailable,
    private val logger: NovelLogger = NovelLogger { _, _, _ -> },
) {
    /** The plugin's site, known once the plugin is loaded: hidden WebViews start on it. */
    @Volatile
    var site: String = ""

    private val noRedirectClient by lazy {
        client
            .newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }
    private val sleeps = ConcurrentHashMap<Long, CompletableDeferred<Boolean>>()
    private val cancelledSleeps = ConcurrentHashMap.newKeySet<Long>()
    private val random = SecureRandom()

    fun install(js: QuickJs) {
        js.define("__host") {
            asyncFunction("fetch") { args -> fetch(args) }
            function("decode") { args -> decode(bytesOf(args[0]), args[1] as? String) }
            function("urlEncode") { args -> urlEncode(args[0] as String, args[1] as String) }
            function("urlDecode") { args -> urlDecode(args[0] as String, args[1] as String) }
            function("randomBytes") { args -> ByteArray((args[0] as Number).toInt()).also(random::nextBytes).asUByteArray() }
            asyncFunction("sleep") { args -> sleep((args[0] as Number).toLong(), (args[1] as Number).toLong()) }
            function("cancelSleep") { args -> cancelSleep((args[0] as Number).toLong()) }
            function("storageGet") { args ->
                val key = args[0] as String
                if (NovelPluginStorage.isReserved(key)) null else storage.get(pluginId, key)
            }
            function("storageSet") { args ->
                val key = args[0] as String
                if (!NovelPluginStorage.isReserved(key)) {
                    storage.set(pluginId, key, args[1] as String, (args[2] as? Number)?.toLong() ?: 0L)
                }
            }
            function("storageDelete") { args ->
                val key = args[0] as String
                if (!NovelPluginStorage.isReserved(key)) storage.delete(pluginId, key)
            }
            function("storageKeys") { _ ->
                buildJsonArray { storage.keys(pluginId).forEach { add(it) } }.toString()
            }
            function("webStorage") { args ->
                val origin = site.toHttpUrlOrNull()?.webOrigin()
                val kind = args[0] as String
                when {
                    origin == null -> null
                    kind == "local" -> storage.get(pluginId, NovelPluginStorage.webStorageKey(kind, origin))
                    kind == "session" -> sessionStorage[pluginId to origin]
                    else -> null
                }
            }
            asyncFunction("webviewFetch") { args -> webview.fetch(args[0] as String, site, args[1] as String) }
            function("log") { args -> logger.log(pluginId, args[0] as String, args[1] as String) }
        }
    }

    private suspend fun fetch(args: Array<Any?>): JsObject {
        val url = args[0] as String
        val method = args[1] as String
        val headers = novelJson.parseToJsonElement(args[2] as String).jsonArray
        val body = args.getOrNull(3)?.let(::bytesOf)
        val manualRedirect = args.getOrNull(4) == true
        val builder = Request.Builder().url(url)
        var contentType: MediaType? = null
        headers.forEach { header ->
            val (name, value) = (header as JsonArray).map { it.jsonPrimitive.content }
            when {
                // OkHttp unpacks gzip only when it asks for it itself
                name.equals("accept-encoding", ignoreCase = true) -> Unit
                name.equals("content-type", ignoreCase = true) -> {
                    contentType = value.toMediaTypeOrNull()
                    builder.header(name, value)
                }
                else -> builder.addHeader(name, value)
            }
        }
        val requestBody =
            when {
                body != null && HttpMethod.permitsRequestBody(method) -> body.toRequestBody(contentType)
                HttpMethod.requiresRequestBody(method) -> ByteArray(0).toRequestBody(contentType)
                else -> null
            }
        builder.method(method, requestBody)
        val response = (if (manualRedirect) noRedirectClient else client).newCall(builder.build()).await()
        return response.use {
            val bytes = readLimited(it.body)
            val meta =
                buildJsonObject {
                    put("status", it.code)
                    put("statusText", it.message)
                    put("url", it.request.url.toString())
                    put("redirected", it.priorResponse != null)
                    putJsonArray("headers") {
                        it.headers.forEach { (name, value) ->
                            addJsonArray {
                                add(name)
                                add(value)
                            }
                        }
                    }
                }
            mapOf("meta" to meta.toString(), "body" to bytes.asUByteArray()).toJsObject()
        }
    }

    private fun readLimited(body: ResponseBody): ByteArray {
        val length = body.contentLength()
        if (length > MAX_RESPONSE_BYTES) throw IOException("Response larger than ${MAX_RESPONSE_BYTES shr 20} MB")
        val out = ByteArrayOutputStream(if (length > 0) length.toInt() else 8192)
        val buffer = ByteArray(8192)
        body.byteStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                out.write(buffer, 0, read)
                if (out.size() > MAX_RESPONSE_BYTES) throw IOException("Response larger than ${MAX_RESPONSE_BYTES shr 20} MB")
            }
        }
        return out.toByteArray()
    }

    private suspend fun sleep(
        millis: Long,
        id: Long,
    ): Boolean {
        if (cancelledSleeps.remove(id)) return false
        val cancel = CompletableDeferred<Boolean>()
        sleeps[id] = cancel
        // clearTimeout may run before this coroutine started
        if (cancelledSleeps.remove(id)) cancel.complete(false)
        return try {
            withTimeoutOrNull(millis) { cancel.await() } ?: true
        } finally {
            sleeps.remove(id)
        }
    }

    private fun cancelSleep(id: Long) {
        val pending = sleeps.remove(id)
        if (pending != null) pending.complete(false) else cancelledSleeps.add(id)
    }

    /** Cancels every pending timer: the context is closing. */
    fun cancelAllSleeps() {
        sleeps.values.forEach { it.complete(false) }
        sleeps.clear()
    }

    companion object {
        const val MAX_RESPONSE_BYTES = 16 shl 20
        private val sessionStorage = ConcurrentHashMap<Pair<String, String>, String>()

        internal fun saveSessionStorage(
            pluginId: String,
            origin: String,
            value: String,
        ) {
            sessionStorage[pluginId to origin] = value
        }

        internal fun clearSessionStorage(pluginId: String) {
            sessionStorage.keys.removeAll { it.first == pluginId }
        }

        /** Bytes from JavaScript: a Uint8Array arrives as UByteArray, an Int8Array as ByteArray. */
        fun bytesOf(value: Any?): ByteArray =
            when (value) {
                null -> ByteArray(0)
                is ByteArray -> value
                is UByteArray -> value.asByteArray()
                is String -> value.toByteArray()
                is List<*> -> ByteArray(value.size) { (value[it] as Number).toByte() }
                else -> throw IllegalArgumentException("Expected bytes, got ${value::class.java.name}")
            }

        fun charsetOf(label: String?): Charset {
            val name =
                label
                    ?.trim()
                    ?.trim('"', '\'')
                    ?.lowercase()
                    .orEmpty()
            if (name.isEmpty() || name == "utf8" || name == "unicode-1-1-utf-8") return Charsets.UTF_8
            return runCatching { Charset.forName(name) }.getOrElse {
                // WHATWG labels Java names differently
                when (name) {
                    "x-sjis", "sjis", "ms_kanji" -> Charset.forName("Shift_JIS")
                    "latin1", "ascii", "us-ascii" -> Charset.forName("windows-1252")
                    else -> Charsets.UTF_8
                }
            }
        }

        fun decode(
            bytes: ByteArray,
            label: String?,
        ): String = String(bytes, charsetOf(label))

        private const val UNRESERVED = "-_.!~*'()"

        /** Like `encodeURIComponent`, on the bytes of [text] in [charset] (the npm `urlencode` package does this). */
        fun urlEncode(
            text: String,
            charset: String,
        ): String {
            val bytes = text.toByteArray(charsetOf(charset))
            return buildString(bytes.size * 3) {
                bytes.forEach { b ->
                    val c = b.toInt() and 0xff
                    if (c < 0x80 && (c.toChar().isLetterOrDigit() || c.toChar() in UNRESERVED)) {
                        append(c.toChar())
                    } else {
                        append('%').append("0123456789ABCDEF"[c shr 4]).append("0123456789ABCDEF"[c and 15])
                    }
                }
            }
        }

        fun urlDecode(
            text: String,
            charset: String,
        ): String {
            val out = ByteArrayOutputStream(text.length)
            var i = 0
            while (i < text.length) {
                val c = text[i]
                if (c == '%' && i + 2 <= text.lastIndex) {
                    val hex = text.substring(i + 1, i + 3).toIntOrNull(16)
                    if (hex != null) {
                        out.write(hex)
                        i += 3
                        continue
                    }
                }
                out.write(c.toString().toByteArray(charsetOf(charset)))
                i++
            }
            return String(out.toByteArray(), charsetOf(charset))
        }
    }
}
// 8SIX <--
