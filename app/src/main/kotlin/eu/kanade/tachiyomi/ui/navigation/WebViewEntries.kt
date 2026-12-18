package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.data.network.webHeadersOf
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.webview.WebViewGraph
import eu.kanade.tachiyomi.feature.webview.screens.WebViewScreen
import eu.kanade.tachiyomi.feature.webview.state.WebViewRequest

internal fun EntryProviderScope<NavKey>.webViewEntry(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
) {
    entry<WebViewRoute> { route ->
        WebViewScreen(
            viewModel =
                viewModel {
                    (graph as WebViewGraph).webViewViewModelFactory.create(webViewRequest(graph = graph, route = route))
                },
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

internal fun webViewRequest(
    graph: AppGraph,
    route: WebViewRoute,
): WebViewRequest =
    WebViewRequest(
        url = route.url,
        title = route.title,
        headers = webHeadersOf(route.sourceId?.let(graph.sourceRegistry::get)),
    )
