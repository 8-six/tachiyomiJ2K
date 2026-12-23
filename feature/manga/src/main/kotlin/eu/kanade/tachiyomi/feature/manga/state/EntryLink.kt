package eu.kanade.tachiyomi.feature.manga.state

/**
 * An address the screen shares or opens once, then reports with [EntryWorkEvent.LinkHandled]. A page of the work or
 * of a chapter opens in the app's WebView when [isWebView], as J2K does.
 */
data class EntryLink(
    val url: String,
    val isShare: Boolean,
    val isWebView: Boolean = false,
)
