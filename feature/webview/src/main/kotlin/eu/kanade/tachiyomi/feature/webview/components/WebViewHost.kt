package eu.kanade.tachiyomi.feature.webview.components

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import eu.kanade.tachiyomi.feature.webview.state.WebViewEvent
import eu.kanade.tachiyomi.feature.webview.state.WebViewRequest

const val WEBVIEW_TAG = "webview"

/**
 * The Android WebView. Every page goes with the source's headers and User-Agent, as J2K's WebViewActivity loads them;
 * links to other apps (intent:, mailto: and the like) are not followed.
 */
@SuppressLint("SetJavaScriptEnabled") // Source log-in and Cloudflare challenges need JavaScript.
@Composable
internal fun WebViewHost(
    request: WebViewRequest,
    holder: WebViewHolder,
    onEvent: (WebViewEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (LocalInspectionMode.current) return

    val send by rememberUpdatedState(onEvent)

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true

                if (request.userAgent != null) settings.userAgentString = request.userAgent
                webChromeClient = WebViewProgressClient { event -> send(event) }
                webViewClient = WebViewPageClient(headers = request.pageHeaders) { event -> send(event) }
                holder.view = this
                loadUrl(request.url, request.pageHeaders)
            }
        },
        onRelease = { view ->
            if (holder.view === view) holder.view = null
            view.destroy()
        },
        modifier = modifier.testTag(WEBVIEW_TAG),
    )
}
