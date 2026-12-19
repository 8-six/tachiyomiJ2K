package eu.kanade.tachiyomi.feature.webview.state

/** The cookies and web storage one site keeps in the shared WebView store, which OkHttp reads too. */
fun interface WebSiteData {
    /** Removes the cookies and storage of [url]'s site. Returns false when the URL has no web origin. */
    suspend fun clear(url: String): Boolean
}
