package eu.kanade.tachiyomi.feature.webview.components

import android.graphics.Bitmap
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import eu.kanade.tachiyomi.feature.webview.state.WebViewEvent

internal class WebViewPageClient(
    private val headers: Map<String, String>,
    private val onGone: (url: String?) -> Unit,
    private val send: (WebViewEvent) -> Unit,
) : WebViewClient() {
    private var hasFailed = false

    override fun shouldOverrideUrlLoading(
        view: WebView,
        request: WebResourceRequest,
    ): Boolean {
        val url = request.url.toString()
        val scheme = request.url.scheme?.lowercase()
        val isWeb = scheme == "http" || scheme == "https"
        val isReloadedWithHeaders = isWeb && headers.isNotEmpty() && request.isForMainFrame

        // J2K loads each link itself to keep the source's headers; blobs and plain links without headers load as is.
        if (isReloadedWithHeaders) view.loadUrl(url, headers)
        return !isWeb || isReloadedWithHeaders
    }

    override fun onPageStarted(
        view: WebView,
        url: String,
        favicon: Bitmap?,
    ) {
        super.onPageStarted(view, url, favicon)
        hasFailed = false
        send(WebViewEvent.PageStarted(url))
    }

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: WebResourceError,
    ) {
        super.onReceivedError(view, request, error)

        if (request.isForMainFrame) {
            hasFailed = true
            send(WebViewEvent.Failed)
        }
    }

    // Unhandled, Android ends the app together with the renderer. This WebView is of no use after it.
    override fun onRenderProcessGone(
        view: WebView,
        detail: RenderProcessGoneDetail?,
    ): Boolean {
        onGone(view.url)
        send(WebViewEvent.Failed)

        return true
    }

    override fun onPageFinished(
        view: WebView,
        url: String,
    ) {
        super.onPageFinished(view, url)

        // WebView finishes its own error page too; reporting it would clear the error.
        if (!hasFailed) send(WebViewEvent.Loaded(title = view.title, url = url))
    }

    override fun doUpdateVisitedHistory(
        view: WebView,
        url: String,
        isReload: Boolean,
    ) {
        super.doUpdateVisitedHistory(view, url, isReload)
        send(
            WebViewEvent.HistoryChanged(
                url = url,
                hasBackHistory = view.canGoBack(),
                hasForwardHistory = view.canGoForward(),
            ),
        )
    }
}
