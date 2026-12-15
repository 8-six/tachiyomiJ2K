package eu.kanade.tachiyomi.feature.webview.state

sealed interface WebViewEvent {
    data class Loaded(
        val title: String?,
    ) : WebViewEvent

    data object Failed : WebViewEvent
}
