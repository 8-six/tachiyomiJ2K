package eu.kanade.tachiyomi.network

import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import java.util.concurrent.CountDownLatch

/** Counts [done] down once the hidden page has an answer to the challenge, or can have none. */
internal class ChallengeClient(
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

    // Unhandled, Android ends the app together with the renderer.
    override fun onRenderProcessGone(
        view: WebView,
        detail: RenderProcessGoneDetail?,
    ): Boolean {
        done.countDown()

        return true
    }

    private companion object {
        val CHALLENGE_CODES = setOf(403, 503)
    }
}
