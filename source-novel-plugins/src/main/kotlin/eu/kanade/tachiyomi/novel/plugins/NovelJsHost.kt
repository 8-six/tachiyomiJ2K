package eu.kanade.tachiyomi.novel.plugins

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.define
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

// Host collaborators are explicit constructor dependencies so each one stays injectable for tests and hosts.
@Suppress("LongParameterList")
@OptIn(ExperimentalUnsignedTypes::class)
class NovelJsHost(
    private val pluginId: String,
    client: OkHttpClient,
    storage: NovelPluginStorage,
    private val webview: NovelWebviewFetcher = NovelWebviewFetcher.Unavailable,
    cookies: NovelPluginCookies = NovelPluginCookies.None,
    private val networkPolicy: NovelNetworkPolicy = NovelNetworkPolicy.PublicOnly,
    private val logger: NovelLogger = NovelLogger { _, _, _ -> },
) {
    /** The plugin's site, known once the plugin is loaded: hidden WebViews start on it. */
    @Volatile
    var site: String = ""

    private val storageBridge =
        NovelJsHostStorage(
            pluginId = pluginId,
            storage = storage,
            site = { site },
        )
    private val http =
        NovelPluginHttp(
            pluginId = pluginId,
            client = client,
            cookies = cookies,
            networkPolicy = networkPolicy,
        )
    private val sleeps = ConcurrentHashMap<Long, CompletableDeferred<Boolean>>()
    private val cancelledSleeps = ConcurrentHashMap.newKeySet<Long>()
    private val random = SecureRandom()

    fun install(js: QuickJs) {
        js.define("__host") {
            asyncFunction("fetch") { args -> http.fetch(args) }
            function("decode") { args ->
                decode(
                    bytes = bytesOf(args.getOrNull(0)),
                    label = args.getOrNull(1) as? String,
                )
            }

            function("urlEncode") { args ->
                urlEncode(
                    text = stringArg(args, 0, "text"),
                    charset = stringArg(args, 1, "charset"),
                )
            }

            function("urlDecode") { args ->
                urlDecode(
                    text = stringArg(args, 0, "text"),
                    charset = stringArg(args, 1, "charset"),
                )
            }

            function("randomBytes") { args -> randomBytes(args) }
            asyncFunction("sleep") { args ->
                sleep(
                    millis = longArg(args, 0, "delay"),
                    id = longArg(args, 1, "id"),
                )
            }

            function("cancelSleep") { args -> cancelSleep(longArg(args, 0, "id")) }
            function("storageGet") { args -> storageBridge.get(args) }
            function("storageSet") { args -> storageBridge.set(args) }
            function("storageDelete") { args -> storageBridge.delete(args) }
            function("storageKeys") { _ -> storageBridge.keys() }
            function("webStorage") { args -> storageBridge.web(args) }
            asyncFunction("webviewFetch") { args -> webviewFetch(args) }
            function("log") { args -> log(args) }
        }
    }

    private fun log(args: Array<Any?>) {
        val rawLevel = args.getOrNull(0) as? String
        val level =
            if (rawLevel == null) {
                "d"
            } else {
                rawLevel.take(1).lowercase(Locale.ROOT).takeIf { it in LOG_LEVELS } ?: "d"
            }

        val message = (args.getOrNull(1) as? String).orEmpty().take(MAX_LOG_CHARS)

        logger.log(
            pluginId = pluginId,
            level = level,
            message = message,
        )
    }

    private fun randomBytes(args: Array<Any?>): UByteArray {
        val rawSize = args.getOrNull(0) as? Number
        val size = requireNotNull(rawSize) { "Size must be a number" }.toInt()

        require(size in 0..MAX_RANDOM_BYTES) { "Random byte count must be in 0..$MAX_RANDOM_BYTES, was $size" }

        return ByteArray(size).also(random::nextBytes).asUByteArray()
    }

    private suspend fun sleep(
        millis: Long,
        id: Long,
    ): Boolean {
        if (cancelledSleeps.remove(id)) return false
        check(sleeps.size < MAX_PENDING_SLEEPS) { "Too many timers" }
        val cancel = CompletableDeferred<Boolean>()

        check(sleeps.putIfAbsent(id, cancel) == null) { "Duplicate timer: $id" }

        // clearTimeout may run before this coroutine starts
        if (cancelledSleeps.remove(id)) cancel.complete(false)
        var isCompleted = true

        try {
            isCompleted =
                withTimeoutOrNull(millis.coerceIn(minimumValue = 0L, maximumValue = MAX_SLEEP_MILLIS)) {
                    cancel.await()
                } ?: true
        } finally {
            sleeps.remove(id, cancel)
        }

        return isCompleted
    }

    private fun cancelSleep(id: Long) {
        val pending = sleeps.remove(id)

        if (pending != null) {
            pending.complete(false)
        } else if (cancelledSleeps.size < MAX_CANCELLED_SLEEPS) {
            cancelledSleeps.add(id)
        }
    }

    /** Cancels the running HTTP calls: the JavaScript call timed out or the context is closing. */
    fun cancelFetches() {
        http.cancelInFlight()
    }

    /** Cancels every pending timer: the context is closing. */
    fun cancelAllSleeps() {
        sleeps.values.forEach { it.complete(false) }
        sleeps.clear()
        cancelledSleeps.clear()
    }

    private suspend fun webviewFetch(args: Array<Any?>): String {
        val url = stringArg(args, 0, "URL")
        val options = stringArg(args, 1, "options")

        val isAllowed =
            options.length <= MAX_WEBVIEW_OPTIONS_CHARS &&
                isSameOrigin(url, site) &&
                url.toHttpUrlOrNull()?.let(networkPolicy::allows) == true

        if (!isAllowed) return WEBVIEW_FAILURE
        return webview.fetch(url, site, options)
    }

    private fun stringArg(
        args: Array<Any?>,
        index: Int,
        name: String,
    ): String = args.getOrNull(index) as? String ?: throw IllegalArgumentException("$name must be a string")

    private fun longArg(
        args: Array<Any?>,
        index: Int,
        name: String,
    ): Long = (args.getOrNull(index) as? Number)?.toLong() ?: throw IllegalArgumentException("$name must be a number")

    companion object {
        const val MAX_RESPONSE_BYTES = 16 shl 20
        private const val MAX_RANDOM_BYTES = 65_536
        private const val MAX_PENDING_SLEEPS = 4096
        private const val MAX_CANCELLED_SLEEPS = 4096
        private const val MAX_SLEEP_MILLIS = 86_400_000L
        private const val MAX_LOG_CHARS = 4096
        private const val MAX_WEBVIEW_OPTIONS_CHARS = 64 shl 10
        private const val MAX_URL_TEXT_CHARS = 1 shl 20
        private const val MAX_CHARSET_LABEL_CHARS = 64
        private const val WEBVIEW_FAILURE = """{"ok":false,"html":""}"""
        private const val UNRESERVED = "-_.!~*'()"
        private const val HEX_DIGITS = "0123456789ABCDEF"
        private const val ASCII_LIMIT = 0x80
        private const val BYTE_MASK = 0xff
        private const val HEX_HIGH_SHIFT = 4
        private const val HEX_LOW_MASK = 0x0f
        private const val HEX_LETTER_OFFSET = 10
        private const val PERCENT_HEX_LENGTH = 3
        private const val MAX_ENCODED_BYTES = 3
        private const val PERCENT_CHAR = '%'

        private val LOG_LEVELS = setOf("d", "i", "w", "e")
        private val UTF8_ALIASES = setOf("utf8", "unicode-1-1-utf-8", "utf-8")
        private val SHIFT_JIS_ALIASES = setOf("x-sjis", "sjis", "ms_kanji", "shift_jis")
        private val WINDOWS_1252_ALIASES = setOf("latin1", "ascii", "us-ascii", "windows-1252")
        private val UNRESERVED_BYTES: Set<Int> =
            (
                ('a'..'z').map(Char::code) +
                    ('A'..'Z').map(Char::code) +
                    ('0'..'9').map(Char::code) +
                    UNRESERVED.map(Char::code)
            ).toSet()

        /** Saves the sessionStorage snapshot captured from the plugin's site WebView. */
        fun saveSessionStorage(
            pluginId: String,
            origin: String,
            value: String,
        ) {
            NovelJsHostStorage.saveSessionStorage(pluginId = pluginId, origin = origin, value = value)
        }

        /** Drops the sessionStorage of an uninstalled plugin. */
        fun clearSessionStorage(pluginId: String) {
            NovelJsHostStorage.clearSessionStorage(pluginId)
        }

        /** As LNReader: only http(s) pages of the plugin's own origin. */
        fun isSameOrigin(
            url: String,
            site: String,
        ): Boolean {
            val target = url.toHttpUrlOrNull()
            val origin = site.toHttpUrlOrNull()

            if (target == null || origin == null) return false
            val isHttpOrigin =
                target.scheme == origin.scheme && target.host == origin.host && target.port == origin.port
            val hasNoCredentials = !hasCredentials(target) && !hasCredentials(origin)

            return isHttpOrigin && hasNoCredentials
        }

        private fun hasCredentials(url: HttpUrl): Boolean = url.username.isNotEmpty() || url.password.isNotEmpty()

        /** Bytes from JavaScript: a Uint8Array arrives as UByteArray, an Int8Array as ByteArray. */
        fun bytesOf(value: Any?): ByteArray =
            when (value) {
                null -> {
                    ByteArray(0)
                }

                is ByteArray -> {
                    value
                }

                is UByteArray -> {
                    value.asByteArray()
                }

                is String -> {
                    value.toByteArray()
                }

                is List<*> -> {
                    ByteArray(value.size) { index ->
                        (value[index] as? Number)?.toByte()
                            ?: throw IllegalArgumentException("Expected bytes, got ${value[index]}")
                    }
                }

                else -> {
                    throw IllegalArgumentException("Expected bytes, got ${value::class.java.name}")
                }
            }

        fun charsetOf(label: String?): Charset {
            val name =
                if (label == null) {
                    ""
                } else {
                    label.trim().trim('"', '\'').lowercase(Locale.ROOT)
                }

            if (name.isEmpty() || name.length > MAX_CHARSET_LABEL_CHARS || name in UTF8_ALIASES) {
                return Charsets.UTF_8
            }

            return when (name) {
                in SHIFT_JIS_ALIASES -> {
                    Charset.forName("Shift_JIS")
                }

                in WINDOWS_1252_ALIASES -> {
                    Charset.forName("windows-1252")
                }

                else -> {
                    try {
                        Charset.forName(name)
                    } catch (_: IllegalArgumentException) {
                        Charsets.UTF_8
                    }
                }
            }
        }

        fun decode(
            bytes: ByteArray,
            label: String?,
        ): String = String(bytes, charsetOf(label))

        /** Like `encodeURIComponent`, on the bytes of [text] in [charset] (the npm `urlencode` package does this). */
        fun urlEncode(
            text: String,
            charset: String,
        ): String {
            require(text.length <= MAX_URL_TEXT_CHARS) { "Text too large to encode: ${text.length} chars" }
            val bytes = text.toByteArray(charsetOf(charset))

            return buildString(bytes.size * MAX_ENCODED_BYTES) {
                for (byte in bytes) {
                    val value = byte.toInt() and BYTE_MASK

                    if (value < ASCII_LIMIT && value in UNRESERVED_BYTES) {
                        append(value.toChar())
                    } else {
                        append(PERCENT_CHAR)
                        append(HEX_DIGITS[value ushr HEX_HIGH_SHIFT])
                        append(HEX_DIGITS[value and HEX_LOW_MASK])
                    }
                }
            }
        }

        fun urlDecode(
            text: String,
            charset: String,
        ): String {
            require(text.length <= MAX_URL_TEXT_CHARS) { "Text too large to decode: ${text.length} chars" }
            val cs = charsetOf(charset)
            val out = ByteArrayOutputStream(text.length)
            var index = 0
            var literalStart = 0

            while (index < text.length) {
                if (text[index] == PERCENT_CHAR && index + PERCENT_HEX_LENGTH - 1 < text.length) {
                    val high = hexDigit(text[index + 1])
                    val low = hexDigit(text[index + 2])

                    if (high >= 0 && low >= 0) {
                        if (index > literalStart) {
                            out.write(text.substring(startIndex = literalStart, endIndex = index).toByteArray(cs))
                        }

                        out.write(high shl HEX_HIGH_SHIFT or low)
                        index += PERCENT_HEX_LENGTH
                        literalStart = index
                        continue
                    }
                }

                index++
            }

            if (literalStart < text.length) out.write(text.substring(literalStart).toByteArray(cs))
            return String(out.toByteArray(), cs)
        }

        private fun hexDigit(char: Char): Int =
            when (char) {
                in '0'..'9' -> char.code - '0'.code
                in 'a'..'f' -> char.code - 'a'.code + HEX_LETTER_OFFSET
                in 'A'..'F' -> char.code - 'A'.code + HEX_LETTER_OFFSET
                else -> -1
            }
    }
}
