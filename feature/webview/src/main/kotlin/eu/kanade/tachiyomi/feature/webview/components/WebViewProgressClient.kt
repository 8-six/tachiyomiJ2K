package eu.kanade.tachiyomi.feature.webview.components

import android.webkit.WebChromeClient
import android.webkit.WebView
import eu.kanade.tachiyomi.feature.webview.state.WebViewEvent

internal class WebViewProgressClient(
    private val send: (WebViewEvent) -> Unit,
) : WebChromeClient() {
    override fun onProgressChanged(
        view: WebView,
        newProgress: Int,
    ) {
        send(WebViewEvent.ProgressChanged(newProgress))
    }
}
