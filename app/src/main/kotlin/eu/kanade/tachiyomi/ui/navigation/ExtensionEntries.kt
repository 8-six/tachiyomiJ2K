package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.extensions.ExtensionsGraph
import eu.kanade.tachiyomi.feature.extensions.screens.ExtensionDetailsScreen
import eu.kanade.tachiyomi.feature.extensions.screens.ExtensionsScreen
import eu.kanade.tachiyomi.feature.extensions.screens.ReposScreen
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/** The Extensions tab, and the repositories and the details that it, the settings and links lead to. */
internal fun EntryProviderScope<NavKey>.extensionEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    requests: ExtensionRequests,
) {
    entry<ExtensionsRoute>(metadata = TabPageMetadata) {
        ExtensionsScreen(
            viewModel = viewModel { (graph as ExtensionsGraph).extensionsViewModel },
            onExtensionClick = { id -> backStack.push(ExtensionDetailsRoute(id)) },
            onStoresClick = { backStack.push(ReposRoute()) },
            onSettingsClick = { backStack.push(SettingsRoute(section = SettingsSection.SOURCES)) },
            onWebsiteClick = { url, title -> backStack.push(WebViewRoute(url = url, title = title)) },
            onMigrationClick = { backStack.push(MigrationSourcesRoute) },
            onMigrate = { keys -> migrationRouteFor(keys)?.let(backStack::push) },
            modifier = Modifier.fillMaxSize(),
            isUpdateAllRequested = requests.isUpdateAllAsked,
            onUpdateAllHandle = { requests.isUpdateAllAsked = false },
            overflowItems = { onDismiss ->
                MainOverflowItems(graph = graph, backStack = backStack, onDismiss = onDismiss)
            },
        )
    }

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
