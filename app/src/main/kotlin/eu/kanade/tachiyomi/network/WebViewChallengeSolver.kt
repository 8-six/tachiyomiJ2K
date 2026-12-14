package eu.kanade.tachiyomi.network

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import okhttp3.Cookie
import okhttp3.Request
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Loads the blocked URL in a hidden WebView with the request's User-Agent (the clearance cookie is bound to it).
 * Succeeds when a `cf_clearance` cookie other than [Cookie] appears. Gives up at once when the WebView gets the page
 * without a challenge (Cloudflare then blocks only OkHttp, which a WebView cannot fix), as J2K does.
 */
class WebViewChallengeSolver(
    private val context: Context,
    private val timeoutSeconds: Long = SOLVE_TIMEOUT_SECONDS,
) : ChallengeSolver {
    private val main = Handler(Looper.getMainLooper())

    override fun solve(
        request: Request,
        oldClearance: Cookie?,
    ): Boolean {
        val url = request.url.toString()
        val isSolved = AtomicBoolean(false)
        val done = CountDownLatch(1)
        var webView: WebView? = null

        main.post {
            val created = createWebView(request.header(USER_AGENT))
            val headers = request.headers.toMultimap().mapValues { it.value.joinToString(",") } - USER_AGENT.lowercase()

            created.webViewClient =
                ChallengeClient(url, done) {
                    isSolved.set(isNewClearance(url, oldClearance))

                    isSolved.get()
                }

            webView = created
            created.loadUrl(url, headers)
        }

        done.await(timeoutSeconds, TimeUnit.SECONDS)
        main.post {
            webView?.stopLoading()
            webView?.destroy()
        }

        return isSolved.get()
    }

    @SuppressLint("SetJavaScriptEnabled") // Cloudflare's challenge is JavaScript.
    private fun createWebView(userAgent: String?): WebView =
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true

            if (userAgent != null) settings.userAgentString = userAgent
        }

    private fun isNewClearance(
        url: String,
        oldClearance: Cookie?,
    ): Boolean {
        val value =
            CookieManager
                .getInstance()
                .getCookie(url)
                ?.split(";")
                ?.map { it.trim() }
                ?.firstOrNull { it.startsWith("$CLOUDFLARE_COOKIE_NAME=") }
                ?.substringAfter("=")

        return value != null && value != oldClearance?.value
    }

    private class ChallengeClient(
        private val url: String,
        private val done: CountDownLatch,
        private val isBypassed: () -> Boolean,
    ) : WebViewClient() {
        private var isChallengeFound = false

        override fun onReceivedHttpError(
            view: WebView,
            request: WebResourceRequest,
            errorResponse: WebResourceResponse,
        ) {
            if (request.isForMainFrame && errorResponse.statusCode in CHALLENGE_CODES) isChallengeFound = true
        }

        override fun onReceivedError(
            view: WebView,
            request: WebResourceRequest,
            error: WebResourceError,
        ) {
            if (request.isForMainFrame) done.countDown()
        }

        override fun onPageFinished(
            view: WebView,
            url: String,
        ) {
            val isPageWithoutChallenge = url == this.url && !isChallengeFound

            if (isBypassed() || isPageWithoutChallenge) done.countDown()
        }
    }

    private companion object {
        const val SOLVE_TIMEOUT_SECONDS = 30L
        const val USER_AGENT = "User-Agent"
        val CHALLENGE_CODES = setOf(403, 503)
    }
}
