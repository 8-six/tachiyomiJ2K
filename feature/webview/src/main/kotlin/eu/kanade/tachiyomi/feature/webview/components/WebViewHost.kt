package eu.kanade.tachiyomi.feature.webview.components

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import android.view.View
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import eu.kanade.tachiyomi.feature.webview.state.WebViewEvent
import eu.kanade.tachiyomi.feature.webview.state.WebViewRequest

const val WEBVIEW_TAG = "webview"

/**
 * The Android WebView. Every page goes with the source's headers and User-Agent, as J2K's WebViewActivity loads them;
 * links to other apps (intent:, mailto: and the like) are not followed.
 */
@Composable
internal fun WebViewHost(
    request: WebViewRequest,
    holder: WebViewHolder,
    onEvent: (WebViewEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Making a WebView holds the main thread for some frames, so the page comes in first.
    var isPageIn by remember { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        isPageIn = true
        onPauseOrDispose {}
    }

    if (LocalInspectionMode.current || holder.isGone || !isPageIn) return

    val send by rememberUpdatedState(onEvent)

    AndroidView(
        factory = { context ->
            val page = createWebView(context)

            if (page == null) {
                holder.onGone(url = holder.resumeUrl)
                send(WebViewEvent.WebViewMissing)
            } else {
                page.open(request = request, holder = holder) { event -> send(event) }
            }

            page ?: View(context)
        },
        onRelease = { view ->
            if (holder.view === view) holder.view = null
            (view as? WebView)?.destroy()
        },
        modifier = modifier.testTag(WEBVIEW_TAG),
    )
}

// Null on a phone without a WebView, or while Android updates it: only ever a RuntimeException of a hidden class.
@Suppress("TooGenericExceptionCaught")
private fun createWebView(context: Context): WebView? =
    try {
        WebView(context)
    } catch (error: RuntimeException) {
        Log.w("WebViewHost", "No WebView to show the page in: ${error.javaClass.name}")
        null
    }

@SuppressLint("SetJavaScriptEnabled") // Source log-in and Cloudflare challenges need JavaScript.
private fun WebView.open(
    request: WebViewRequest,
    holder: WebViewHolder,
    send: (WebViewEvent) -> Unit,
) {
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.loadWithOverviewMode = true
    settings.useWideViewPort = true

    if (request.userAgent != null) settings.userAgentString = request.userAgent
    webChromeClient = WebViewProgressClient(send)
    webViewClient = WebViewPageClient(headers = request.pageHeaders, onGone = holder::onGone, send = send)
    holder.view = this
    loadUrl(holder.resumeUrl ?: request.url, request.pageHeaders)
}
