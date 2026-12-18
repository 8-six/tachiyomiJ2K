package eu.kanade.tachiyomi.feature.webview.components

import android.webkit.WebView
import androidx.compose.runtime.Stable

/** The live WebView, so the chrome can move through its history and reload it. Empty in previews and screenshots. */
@Stable
class WebViewHolder {
    internal var view: WebView? = null

    fun goBack() {
        view?.takeIf { it.canGoBack() }?.goBack()
    }

    fun goForward() {
        view?.takeIf { it.canGoForward() }?.goForward()
    }

    fun reload() {
        view?.reload()
    }

    /** Runs [script] in the page and hands its JSON result, or null without a page. */
    fun evaluate(
        script: String,
        onResult: (url: String?, json: String?) -> Unit,
    ) {
        val current = view

        if (current == null) {
            onResult(null, null)
        } else {
            current.evaluateJavascript(script) { json -> onResult(current.url, json) }
        }
    }
}
