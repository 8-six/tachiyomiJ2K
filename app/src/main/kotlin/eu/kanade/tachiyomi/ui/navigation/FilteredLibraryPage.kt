package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.library.LibraryGraph
import eu.kanade.tachiyomi.feature.library.screens.FilteredLibraryScreen

/** The filtered library with a ViewModel of its own, so the library's tab keeps its state. */
@Composable
internal fun FilteredLibraryPage(
    graph: AppGraph,
    route: FilteredLibraryRoute,
    backStack: NavBackStack<NavKey>,
    modifier: Modifier = Modifier,
) {
    FilteredLibraryScreen(
        viewModel = viewModel { (graph as LibraryGraph).libraryViewModel },
        categoriesViewModel = viewModel { (graph as LibraryGraph).categoriesViewModel },
        title = route.title,
        scope = remember(route) { route.toScope() },
        query = route.query,
        onEntryClick = { key ->
            backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path))
        },
        onBack = { backStack.removeLastOrNull() },
        modifier = modifier,
        onMigrate = { keys -> migrationRouteFor(keys)?.let(backStack::add) },
    )
}
