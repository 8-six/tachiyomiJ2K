package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.browse.BrowseGraph
import eu.kanade.tachiyomi.feature.browse.screens.BrowseScreen
import eu.kanade.tachiyomi.feature.browse.screens.GlobalSearchScreen
import eu.kanade.tachiyomi.feature.browse.screens.LocalFoldersScreen
import eu.kanade.tachiyomi.feature.browse.screens.SourceScreen
import eu.kanade.tachiyomi.feature.browse.screens.SourceSettingsScreen
import eu.kanade.tachiyomi.feature.browse.screens.SourcesFilterScreen
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchRowStatus

internal fun EntryProviderScope<NavKey>.browseEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
) {
    entry<BrowseRoute>(metadata = TabPageMetadata) {
        val browseViewModel = viewModel { (graph as BrowseGraph).browseViewModel }

        BrowseScreen(
            viewModel = browseViewModel,
            onSourceClick = { source, isLatest ->
                backStack.push(SourceRoute(sourceId = source.id, name = source.name, isLatest = isLatest))
            },
            onFilterClick = { backStack.push(SourcesFilterRoute) },
            onWorkClick = { key ->
                val shelf = browseViewModel.state.value.shelves[key.sourceId]
                val found = shelf?.run { entries.firstOrNull { entry -> entry.item.key == key } }

                backStack.push(entryRoute(key = key, found = found))
            },
            onWebViewClick = { source, url ->
                backStack.push(WebViewRoute(url = url, sourceId = source.id, title = source.name))
            },
            modifier = Modifier.fillMaxSize(),
            onLocalFoldersClick = { backStack.push(LocalFoldersRoute) },
            onSourceSettingsClick = { source ->
                backStack.push(SourceSettingsRoute(sourceId = source.id, name = source.name))
            },
            onGlobalSearch = { query -> backStack.push(GlobalSearchRoute(query)) },
            overflowItems = { onDismiss ->
                MainOverflowItems(graph = graph, backStack = backStack, onDismiss = onDismiss)
            },
        )
    }

    entry<SourceSettingsRoute> { route ->
        SourceSettingsScreen(
            viewModel = viewModel { (graph as BrowseGraph).sourceSettingsViewModelFactory.create(route.sourceId) },
            title = route.name,
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<LocalFoldersRoute> {
        LocalFoldersScreen(
            viewModel = viewModel { (graph as BrowseGraph).localFoldersViewModel },
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<SourcesFilterRoute> {
        SourcesFilterScreen(
            viewModel = viewModel { (graph as BrowseGraph).sourcesFilterViewModel },
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.fillMaxSize(),
        )
    }

    sourceEntries(graph = graph, backStack = backStack)
}

// A source's own list and global search, which opens it with the query.
private fun EntryProviderScope<NavKey>.sourceEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
) {
    entry<GlobalSearchRoute> { route ->
        val searchViewModel =
            viewModel {
                (graph as BrowseGraph).globalSearchViewModelFactory.create(
                    query = route.query,
                    extensionFilter = route.extensionFilter,
                )
            }

        GlobalSearchScreen(
            viewModel = searchViewModel,
            onBack = { backStack.removeLastOrNull() },
            onEntryClick = { key ->
                val found =
                    searchViewModel.state.value.rows
                        .flatMap { row -> (row.status as? GlobalSearchRowStatus.Results)?.entries.orEmpty() }
                        .firstOrNull { entry -> entry.item.key == key }

                backStack.push(entryRoute(key = key, found = found))
            },
            onSourceClick = { source, search ->
                backStack.push(SourceRoute(sourceId = source.id, name = source.name, search = search))
            },
            onWebViewClick = { source, url ->
                backStack.push(WebViewRoute(url = url, sourceId = source.id, title = source.name))
            },
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<MergeSearchRoute> { route -> MergeSearchDestination(graph = graph, route = route, backStack = backStack) }

    entry<SourceRoute> { route ->
        val sourceViewModel =
            viewModel {
                (graph as BrowseGraph).sourceViewModelFactory.create(
                    sourceId = route.sourceId,
                    isLatest = route.isLatest,
                    initialSearch = route.search,
                )
            }

        SourceScreen(
            viewModel = sourceViewModel,
            onBack = { backStack.removeLastOrNull() },
            onEntryClick = { key ->
                val found =
                    sourceViewModel.state.value.entries
                        .firstOrNull { entry -> entry.item.key == key }

                backStack.push(entryRoute(key = key, found = found))
            },
            onSettingsClick = { backStack.push(SourceSettingsRoute(sourceId = route.sourceId, name = route.name)) },
            onWebViewClick = { url ->
                backStack.push(WebViewRoute(url = url, sourceId = route.sourceId, title = route.name))
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
