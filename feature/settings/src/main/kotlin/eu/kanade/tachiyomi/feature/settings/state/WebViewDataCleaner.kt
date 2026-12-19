package eu.kanade.tachiyomi.feature.settings.state

/** Clears the WebView's cookies and web storage, which OkHttp shares; false when the WebView could not be reached. */
fun interface WebViewDataCleaner {
    suspend fun clear(): Boolean
}
