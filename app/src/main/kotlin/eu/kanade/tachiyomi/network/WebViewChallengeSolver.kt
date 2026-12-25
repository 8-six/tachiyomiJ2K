package eu.kanade.tachiyomi.network

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebView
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

            if (created == null) {
                done.countDown()
            } else {
                val headers = request.headers.toMultimap().mapValues { it.value.joinToString(",") }

                created.webViewClient =
                    ChallengeClient(url, done) {
                        isSolved.set(isNewClearance(url, oldClearance))

                        isSolved.get()
                    }

                webView = created
                created.loadUrl(url, headers - USER_AGENT.lowercase())
            }
        }

        done.await(timeoutSeconds, TimeUnit.SECONDS)
        main.post {
            webView?.stopLoading()
            webView?.destroy()
        }

        return isSolved.get()
    }

    // Null on a phone without a WebView, or while Android updates it: only ever a RuntimeException of a hidden class.
    @Suppress("TooGenericExceptionCaught")
    @SuppressLint("SetJavaScriptEnabled") // Cloudflare's challenge is JavaScript.
    private fun createWebView(userAgent: String?): WebView? =
        try {
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true

                if (userAgent != null) settings.userAgentString = userAgent
            }
        } catch (error: RuntimeException) {
            Log.w(TAG, "No WebView for the challenge: ${error.javaClass.name}")
            null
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

    private companion object {
        const val TAG = "WebViewChallenge"
        const val SOLVE_TIMEOUT_SECONDS = 30L
        const val USER_AGENT = "User-Agent"
    }
}
