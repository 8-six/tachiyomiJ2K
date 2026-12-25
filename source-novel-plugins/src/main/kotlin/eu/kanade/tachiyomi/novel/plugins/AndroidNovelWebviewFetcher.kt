package eu.kanade.tachiyomi.novel.plugins

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.IOException

/**
 * Loads a page of the plugin's site in a hidden WebView, waits for an optional selector and returns the final HTML.
 * One page at a time, as in LNReader. The WebView shares the app cookies.
 */
class AndroidNovelWebviewFetcher(
    private val context: Context,
    private val userAgent: String? = null,
) : NovelWebviewFetcher {
    private val mutex = Mutex()

    override suspend fun fetch(
        url: String,
        site: String,
        optionsJson: String,
    ): String {
        if (!isSameOrigin(url = url, site = site)) return result(ok = false, html = "")

        val options = parseOptions(optionsJson)

        return mutex.withLock {
            withContext(Dispatchers.Main) {
                val html = loadSafely(url = url, options = options)

                result(ok = html != null, html = html.orEmpty())
            }
        }
    }

    @Suppress("TooGenericExceptionCaught") // WebView and serialization failures become a failed fetch value.
    private suspend fun loadSafely(
        url: String,
        options: Options,
    ): String? =
        try {
            load(url = url, options = options)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "WebView fetch failed", e)

            null
        }

    @SuppressLint("SetJavaScriptEnabled") // LNReader plugins parse JavaScript-rendered pages.
    private suspend fun load(
        url: String,
        options: Options,
    ): String? {
        val webView = WebView(context)

        try {
            val loaded = CompletableDeferred<Unit>()

            webView.settings.javaScriptEnabled = true
            webView.settings.domStorageEnabled = true
            userAgent?.let { value -> webView.settings.userAgentString = value }

            webView.webViewClient =
                object : WebViewClient() {
                    override fun onPageFinished(
                        view: WebView,
                        url: String,
                    ) {
                        loaded.complete(Unit)
                    }

                    // Unhandled, Android ends the app together with the renderer. A page that was loaded already
                    // gives no more answers, and the timeout ends the fetch.
                    override fun onRenderProcessGone(
                        view: WebView,
                        detail: RenderProcessGoneDetail?,
                    ): Boolean {
                        loaded.completeExceptionally(IOException("Android closed the page while it loaded"))

                        return true
                    }
                }

            webView.loadUrl(url)

            return withTimeoutOrNull(options.timeoutMillis) {
                loaded.await()

                val selector = options.selector

                if (selector != null) {
                    val query = "!!document.querySelector(${JsonPrimitive(selector)})"

                    while (webView.evaluate(query) != "true") {
                        delay(POLL_MILLIS)
                    }
                }

                delay(options.settleMillis)

                webView.evaluate("document.documentElement.outerHTML")?.let { value ->
                    Json.decodeFromString<String>(value)
                }
            }
        } finally {
            webView.stopLoading()
            webView.destroy()
        }
    }

    private suspend fun WebView.evaluate(script: String): String? {
        val done = CompletableDeferred<String?>()

        evaluateJavascript(script) { result -> done.complete(result) }

        return done.await()
    }

    private fun parseOptions(optionsJson: String): Options {
        val root =
            try {
                Json.parseToJsonElement(optionsJson).jsonObject
            } catch (_: SerializationException) {
                JsonObject(emptyMap())
            }

        return Options(
            selector = (root["waitForSelector"] as? JsonPrimitive)?.contentOrNull,
            timeoutMillis = (root["timeoutMs"] as? JsonPrimitive)?.longOrNull ?: DEFAULT_TIMEOUT_MILLIS,
            settleMillis = (root["settleMs"] as? JsonPrimitive)?.longOrNull ?: DEFAULT_SETTLE_MILLIS,
        )
    }

    private data class Options(
        val selector: String?,
        val timeoutMillis: Long,
        val settleMillis: Long,
    )

    companion object {
        private const val TAG = "NovelWebView"
        private const val DEFAULT_TIMEOUT_MILLIS = 15_000L
        private const val DEFAULT_SETTLE_MILLIS = 300L
        private const val POLL_MILLIS = 250L

        /** As LNReader: only http(s) pages of the plugin's own origin. */
        fun isSameOrigin(
            url: String,
            site: String,
        ): Boolean {
            val target = url.toHttpUrlOrNull()
            val origin = site.toHttpUrlOrNull()

            return target != null &&
                origin != null &&
                target.scheme == origin.scheme &&
                target.host == origin.host &&
                target.port == origin.port
        }

        private fun result(
            ok: Boolean,
            html: String,
        ): String =
            buildJsonObject {
                put(key = "ok", value = ok)
                put(key = "html", value = html)
            }.toString()
    }
}
