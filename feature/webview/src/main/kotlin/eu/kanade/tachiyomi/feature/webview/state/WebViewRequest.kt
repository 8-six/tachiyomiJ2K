package eu.kanade.tachiyomi.feature.webview.state

import androidx.compose.runtime.Immutable

/**
 * What to open: the page, the title to show until it loads, and the source's headers (User-Agent included), sent with
 * every page as J2K's WebViewActivity does. Clearance cookies are bound to the User-Agent, so it must match OkHttp's.
 */
@Immutable
data class WebViewRequest(
    val url: String,
    val title: String = "",
    val headers: Map<String, String> = emptyMap(),
) {
    val userAgent: String?
        get() = headers.entries.firstOrNull { (name, _) -> name.equals(USER_AGENT, ignoreCase = true) }?.value

    /** The headers WebView takes with a URL; it sets the User-Agent through its settings instead. */
    val pageHeaders: Map<String, String>
        get() = headers.filterKeys { name -> !name.equals(USER_AGENT, ignoreCase = true) }

    private companion object {
        const val USER_AGENT = "User-Agent"
    }
}
