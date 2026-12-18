package eu.kanade.tachiyomi.feature.manga.state

/**
 * An address the screen shares or opens once, then reports with [EntryWorkEvent.LinkHandled]. The work's own page
 * opens in the app's WebView when [isWebView], as J2K's WebView button does; a chapter's opens in the browser.
 */
data class EntryLink(
    val url: String,
    val isShare: Boolean,
    val isWebView: Boolean = false,
)
