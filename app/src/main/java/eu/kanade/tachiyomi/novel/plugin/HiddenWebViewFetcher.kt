package eu.kanade.tachiyomi.novel.plugin

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.novel.runtime.NovelWebviewFetcher
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import timber.log.Timber

// 8SIX -->

/**
 * LNReader's `fetchViaWebview`: loads a page of the plugin's own site in a hidden WebView, waits for a selector, and
 * returns the final HTML. The WebView shares the app's cookies, so a passed site check is reused by plain requests.
 * One page at a time, as in LNReader.
 */
class HiddenWebViewFetcher(
    private val context: Context,
    private val network: NetworkHelper,
) : NovelWebviewFetcher {
    private val mutex = Mutex()

    override suspend fun fetch(
        url: String,
        site: String,
        optionsJson: String,
    ): String {
        val options = runCatching { Json.parseToJsonElement(optionsJson).jsonObject }.getOrElse { JsonObject(emptyMap()) }
        if (!isSameOrigin(url, site)) return result(false, "")
        val selector = (options["waitForSelector"] as? JsonPrimitive)?.contentOrNull
        val timeout = options["timeoutMs"]?.jsonPrimitive?.longOrNull ?: DEFAULT_TIMEOUT_MILLIS
        val settle = options["settleMs"]?.jsonPrimitive?.longOrNull ?: DEFAULT_SETTLE_MILLIS
        return mutex.withLock {
            withContext(Dispatchers.Main) {
                val html = runCatching { load(url, selector, timeout, settle) }.onFailure(Timber::w).getOrNull()
                result(html != null, html.orEmpty())
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun load(
        url: String,
        selector: String?,
        timeout: Long,
        settle: Long,
    ): String? {
        val webView = WebView(context)
        try {
            val loaded = CompletableDeferred<Unit>()
            webView.settings.javaScriptEnabled = true
            webView.settings.domStorageEnabled = true
            webView.settings.userAgentString = network.defaultUserAgent
            webView.webViewClient =
                object : WebViewClient() {
                    override fun onPageFinished(
                        view: WebView,
                        url: String,
                    ) {
                        loaded.complete(Unit)
                    }
                }
            webView.loadUrl(url)
            return withTimeoutOrNull(timeout) {
                loaded.await()
                // A site check reloads the page: wait for the selector rather than for the first load
                if (selector != null) {
                    val query = "!!document.querySelector(${JsonPrimitive(selector)})"
                    while (webView.evaluate(query) != "true") delay(POLL_MILLIS)
                }
                delay(settle)
                webView.evaluate("document.documentElement.outerHTML")?.let { Json.decodeFromString<String>(it) }
            }
        } finally {
            webView.stopLoading()
            webView.destroy()
        }
    }

    private suspend fun WebView.evaluate(script: String): String? {
        val done = CompletableDeferred<String?>()
        evaluateJavascript(script) { done.complete(it) }
        return done.await()
    }

    companion object {
        private const val DEFAULT_TIMEOUT_MILLIS = 15_000L
        private const val DEFAULT_SETTLE_MILLIS = 300L
        private const val POLL_MILLIS = 250L

        /** As LNReader: only http(s) pages of the plugin's own origin. */
        fun isSameOrigin(
            url: String,
            site: String,
        ): Boolean {
            val target = url.toHttpUrlOrNull() ?: return false
            val origin = site.toHttpUrlOrNull() ?: return false
            return target.scheme == origin.scheme && target.host == origin.host && target.port == origin.port
        }

        private fun result(
            ok: Boolean,
            html: String,
        ) = buildJsonObject {
            put("ok", ok)
            put("html", html)
        }.toString()
    }
}
// 8SIX <--
