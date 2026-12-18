package eu.kanade.tachiyomi.feature.webview.state

import dev.zacsweers.metro.Inject

@Inject
class WebViewViewModelFactory(
    private val siteData: AndroidWebSiteData,
) {
    fun create(request: WebViewRequest): WebViewViewModel = WebViewViewModel(request = request, siteData = siteData)
}
