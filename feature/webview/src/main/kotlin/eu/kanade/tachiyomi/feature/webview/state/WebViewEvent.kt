package eu.kanade.tachiyomi.feature.webview.state

sealed interface WebViewEvent {
    data class PageStarted(
        val url: String,
    ) : WebViewEvent

    data class ProgressChanged(
        val progress: Int,
    ) : WebViewEvent

    data class Loaded(
        val title: String?,
        val url: String? = null,
    ) : WebViewEvent

    data class HistoryChanged(
        val url: String,
        val hasBackHistory: Boolean,
        val hasForwardHistory: Boolean,
    ) : WebViewEvent

    data object Failed : WebViewEvent

    data object WebViewMissing : WebViewEvent

    data object Retried : WebViewEvent

    data object Refreshed : WebViewEvent

    data object ClearDataRequested : WebViewEvent

    data object ClearDataDismissed : WebViewEvent

    data object ClearDataConfirmed : WebViewEvent

    data object LinkCopied : WebViewEvent

    data object MessageShown : WebViewEvent
}
