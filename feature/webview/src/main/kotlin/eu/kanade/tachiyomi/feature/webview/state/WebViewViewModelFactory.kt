package eu.kanade.tachiyomi.feature.webview.state

import dev.zacsweers.metro.Inject

@Inject
class WebViewViewModelFactory {
    fun create(
        url: String,
        title: String = "",
    ): WebViewViewModel = WebViewViewModel(url = url, initialTitle = title)
}
