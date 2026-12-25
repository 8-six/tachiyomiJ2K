package eu.kanade.tachiyomi.feature.webview.components

import android.webkit.WebView
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The live WebView, so the chrome can move through its history and reload it. Empty in previews and screenshots. */
@Stable
class WebViewHolder {
    internal var view: WebView? = null

    /** There is no WebView to show: the phone has none, or Android ended the one there was. */
    internal var isGone by mutableStateOf(false)
        private set

    /** The page to open in the next WebView, when it is not the first one. */
    internal var resumeUrl: String? = null
        private set

    internal fun onGone(url: String?) {
        view = null
        resumeUrl = url
        isGone = true
    }

    fun goBack() {
        view?.takeIf { it.canGoBack() }?.goBack()
    }

    fun goForward() {
        view?.takeIf { it.canGoForward() }?.goForward()
    }

    /** Loads the page again, in a new WebView when there is none. */
    fun reload() {
        isGone = false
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
