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
import eu.kanade.tachiyomi.feature.browse.screens.LocalFoldersScreen
import eu.kanade.tachiyomi.feature.browse.screens.SourceSettingsScreen
import eu.kanade.tachiyomi.feature.browse.screens.SourcesFilterScreen
import eu.kanade.tachiyomi.ui.browse.SourcePlaceholderScreen

internal fun EntryProviderScope<NavKey>.browseEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
) {
    entry<BrowseRoute> {
        BrowseScreen(
            viewModel = viewModel { (graph as BrowseGraph).browseViewModel },
            onSourceClick = { source, isLatest ->
                backStack.add(SourceRoute(sourceId = source.id, name = source.name, isLatest = isLatest))
            },
            onFilterClick = { backStack.add(SourcesFilterRoute) },
            onSettingsClick = { backStack.add(SettingsRoute()) },
            modifier = Modifier.fillMaxSize(),
            onLocalFoldersClick = { backStack.add(LocalFoldersRoute) },
            onSourceSettingsClick = { source ->
                backStack.add(SourceSettingsRoute(sourceId = source.id, name = source.name))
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

    entry<SourceRoute> { route ->
        SourcePlaceholderScreen(
            name = route.name,
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
