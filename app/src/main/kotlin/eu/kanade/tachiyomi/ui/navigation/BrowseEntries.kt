package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.ui.cover.CoverOrigins
import eu.kanade.tachiyomi.core.ui.cover.LocalSharedCoverSelection
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.browse.BrowseGraph
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheetPage
import eu.kanade.tachiyomi.feature.browse.screens.BrowseScreen
import eu.kanade.tachiyomi.feature.browse.screens.GlobalSearchScreen
import eu.kanade.tachiyomi.feature.browse.screens.LocalFoldersScreen
import eu.kanade.tachiyomi.feature.browse.screens.SourceScreen
import eu.kanade.tachiyomi.feature.browse.screens.SourceSettingsScreen
import eu.kanade.tachiyomi.feature.browse.screens.SourcesFilterScreen
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchRowStatus
import eu.kanade.tachiyomi.feature.extensions.ExtensionsGraph
import eu.kanade.tachiyomi.feature.extensions.screens.ExtensionDetailsScreen
import eu.kanade.tachiyomi.feature.extensions.screens.ExtensionsPane
import eu.kanade.tachiyomi.feature.extensions.screens.ReposPane
import eu.kanade.tachiyomi.feature.extensions.screens.ReposScreen
import eu.kanade.tachiyomi.feature.migration.MigrationGraph
import eu.kanade.tachiyomi.feature.migration.screens.MigrationSourcesScreen
import eu.kanade.tachiyomi.feature.settings.SettingsSection

internal fun EntryProviderScope<NavKey>.browseEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    sheet: BrowseSheetRequests,
) {
    entry<BrowseRoute>(metadata = TabPageMetadata) {
        BrowseScreen(
            viewModel = viewModel { (graph as BrowseGraph).browseViewModel },
            onSourceClick = { source, isLatest ->
                backStack.push(SourceRoute(sourceId = source.id, name = source.name, isLatest = isLatest))
            },
            onFilterClick = { backStack.push(SourcesFilterRoute) },
            modifier = Modifier.fillMaxSize(),
            onLocalFoldersClick = { backStack.push(LocalFoldersRoute) },
            onSourceSettingsClick = { source ->
                backStack.push(SourceSettingsRoute(sourceId = source.id, name = source.name))
            },
            onGlobalSearch = { query -> backStack.push(GlobalSearchRoute(query)) },
            sheetPage = { page ->
                BrowseSheetContent(page = page, graph = graph, backStack = backStack, sheet = sheet)
            },
            isSheetRequested = sheet.isOpenAsked,
            onSheetRequestHandle = { sheet.isOpenAsked = false },
            onSheetClose = sheet.onClose,
            overflowItems = { onDismiss ->
                MainOverflowItems(graph = graph, backStack = backStack, onDismiss = onDismiss)
            },
        )
    }

    extensionEntries(graph = graph, backStack = backStack)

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

// The pages of the Browse sheet, the screens of the extension, repository and migration features.
@Composable
private fun BrowseSheetContent(
    page: BrowseSheetPage,
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    sheet: BrowseSheetRequests,
) {
    when (page) {
        BrowseSheetPage.EXTENSIONS -> {
            ExtensionsPane(
                viewModel = viewModel { (graph as ExtensionsGraph).extensionsViewModel },
                onExtensionClick = { id -> backStack.push(ExtensionDetailsRoute(id)) },
                onSettingsClick = { backStack.push(SettingsRoute(section = SettingsSection.SOURCES)) },
                onWebsiteClick = { url, title -> backStack.push(WebViewRoute(url = url, title = title)) },
                isUpdateAllRequested = sheet.isUpdateAllAsked,
                onUpdateAllHandle = { sheet.isUpdateAllAsked = false },
            )
        }

        BrowseSheetPage.REPOSITORIES -> {
            ReposPane(viewModel = viewModel { (graph as ExtensionsGraph).reposViewModel })
        }

        BrowseSheetPage.MIGRATION -> {
            MigrationSourcesScreen(
                viewModel = viewModel { (graph as MigrationGraph).migrationViewModelFactory.createSources() },
                onBack = {},
                onMigrate = { keys -> migrationRouteFor(keys)?.let(backStack::push) },
                isEmbedded = true,
            )
        }
    }
}

// The full screens that settings, deep links and the sheet's pages lead to.
private fun EntryProviderScope<NavKey>.extensionEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
) {
    entry<ReposRoute> { route ->
        ReposScreen(
            viewModel = viewModel { (graph as ExtensionsGraph).reposViewModel },
            addUrl = route.addUrl,
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<ExtensionDetailsRoute> { route ->
        ExtensionDetailsScreen(
            viewModel = viewModel { (graph as ExtensionsGraph).extensionDetailsViewModelFactory.create(route.id) },
            onBack = { backStack.removeLastOrNull() },
            onSourceSettingsClick = { sourceId, name -> backStack.push(SourceSettingsRoute(sourceId, name)) },
            modifier = Modifier.fillMaxSize(),
        )
    }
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

        val covers = LocalSharedCoverSelection.current

        GlobalSearchScreen(
            viewModel = searchViewModel,
            onBack = { backStack.removeLastOrNull() },
            onEntryClick = { key ->
                val found =
                    searchViewModel.state.value.rows
                        .flatMap { row -> (row.status as? GlobalSearchRowStatus.Results)?.entries.orEmpty() }
                        .firstOrNull { entry -> entry.item.key == key }

                val fallback = CoverOrigins.GLOBAL_SEARCH
                val origin = covers?.originOf(work = key, fallback = fallback) ?: fallback

                backStack.push(entryRoute(key = key, found = found, coverOrigin = origin))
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

        val covers = LocalSharedCoverSelection.current

        SourceScreen(
            viewModel = sourceViewModel,
            onBack = { backStack.removeLastOrNull() },
            onEntryClick = { key ->
                val found =
                    sourceViewModel.state.value.entries
                        .firstOrNull { entry -> entry.item.key == key }

                val origin = covers?.originOf(work = key, fallback = CoverOrigins.BROWSE) ?: CoverOrigins.BROWSE

                backStack.push(entryRoute(key = key, found = found, coverOrigin = origin))
            },
            onSettingsClick = { backStack.push(SourceSettingsRoute(sourceId = route.sourceId, name = route.name)) },
            onWebViewClick = { url ->
                backStack.push(WebViewRoute(url = url, sourceId = route.sourceId, title = route.name))
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
