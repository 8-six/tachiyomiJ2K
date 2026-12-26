package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.library.LibraryGraph
import eu.kanade.tachiyomi.feature.library.screens.FilteredLibraryScreen
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import kotlinx.coroutines.launch

/** The filtered library with a ViewModel of its own, so the library's tab keeps its state. */
@Composable
internal fun FilteredLibraryPage(
    graph: AppGraph,
    route: FilteredLibraryRoute,
    backStack: NavBackStack<NavKey>,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    val readingTransitionKey =
        remember {
            { key: WorkKey -> libraryChapterTransitionKey(sourceId = key.sourceId, path = key.path) }
        }

    FilteredLibraryScreen(
        viewModel = viewModel { (graph as LibraryGraph).libraryViewModel },
        title = route.title,
        scope = remember(route) { route.toScope() },
        query = route.query,
        onEntryClick = { key ->
            backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path))
        },
        onBack = { backStack.removeLastOrNull() },
        modifier = modifier,
        onEditCategories = { kind -> backStack.add(CategoriesRoute(kind = kind)) },
        onLibrarySettings = { backStack.add(SettingsRoute(section = SettingsSection.LIBRARY)) },
        onMigrate = { keys -> migrationRouteFor(keys)?.let(backStack::add) },
        onStartReading = { key ->
            val entry = EntryRoute(sourceId = key.sourceId, path = key.path)

            coroutineScope.launch {
                backStack.add(
                    graph.nextChapterRoutes.routeFor(
                        entry = entry,
                        transition = ReaderTransition(isFromLibrary = true),
                    ) ?: entry,
                )
            }
        },
        readingTransitionKey = readingTransitionKey,
    )
}
