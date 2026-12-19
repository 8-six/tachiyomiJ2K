package eu.kanade.tachiyomi.feature.webview

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.webview.state.WebViewViewModelFactory

/** Merged into the app graph; the WebView route builds its ViewModel from the factory. */
@ContributesTo(AppScope::class)
interface WebViewGraph {
    val webViewViewModelFactory: WebViewViewModelFactory
}
