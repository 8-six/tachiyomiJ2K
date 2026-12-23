package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.data.network.webHeadersOf
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.extension.novel.NovelPluginSource
import eu.kanade.tachiyomi.feature.manga.state.EntryLinkChapter
import eu.kanade.tachiyomi.feature.webview.WebViewGraph
import eu.kanade.tachiyomi.feature.webview.screens.WebViewScreen
import eu.kanade.tachiyomi.feature.webview.state.WebViewRequest
import eu.kanade.tachiyomi.novel.plugins.NovelPluginStorage
import eu.kanade.tachiyomi.novel.plugins.NovelWebSession
import eu.kanade.tachiyomi.source.Source
import kotlinx.coroutines.launch

internal fun EntryProviderScope<NavKey>.webViewEntry(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
) {
    entry<WebViewRoute> { route ->
        val source = route.sourceId?.let(graph.sourceRegistry::get)
        val context = LocalContext.current

        WebViewScreen(
            viewModel =
                viewModel {
                    (graph as WebViewGraph).webViewViewModelFactory.create(webViewRequest(graph = graph, route = route))
                },
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.fillMaxSize(),
            onSessionCapture = novelSessionCapture(source = source, storage = graph.novelPluginStorage),
            appLinkFor = { url ->
                graph.extensionLinks.intentFor(url)?.let { link -> { context.startActivity(link) } }
            },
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

/** Saves the web storage log-in of a novel plugin's site when the WebView closes; other sources keep only cookies. */
internal fun novelSessionCapture(
    source: Source?,
    storage: NovelPluginStorage,
): ((url: String, json: String) -> Unit)? =
    (source as? NovelPluginSource)?.let { plugin ->
        sessionCapture(pluginId = plugin.pluginId, site = plugin.site, storage = storage)
    }

internal fun sessionCapture(
    pluginId: String,
    site: String,
    storage: NovelPluginStorage,
): (url: String, json: String) -> Unit {
    val session = NovelWebSession(pluginId = pluginId, site = site, storage = storage)

    return { url, json -> session.save(pageUrl = url, snapshot = json) }
}

/** J2K's reader menu item: opens the chapter's page in the WebView, with the source's headers and cookies. */
@Composable
internal fun rememberChapterWebViewOpener(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    key: WorkKey,
): (chapterPath: String) -> Unit {
    val scope = rememberCoroutineScope()

    return remember(graph, backStack, key, scope) {
        { chapterPath ->
            scope.launch {
                val chapter = EntryLinkChapter(path = chapterPath, title = "", chapterNumber = null)
                val url = graph.entryLinks.chapterUrl(key = key, chapter = chapter)

                if (url != null) backStack.add(WebViewRoute(url = url, sourceId = key.sourceId))
            }
        }
    }
}
