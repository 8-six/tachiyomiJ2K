package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.library.LibraryGraph
import eu.kanade.tachiyomi.feature.library.screens.LibraryScreen
import eu.kanade.tachiyomi.ui.start.StartScreen

@Composable
fun TachiNavDisplay(
    graph: AppGraph,
    modifier: Modifier = Modifier,
) {
    val backStack = rememberNavBackStack(StartRoute)

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider =
            entryProvider {
                entry<StartRoute> {
                    StartScreen(
                        viewModel = viewModel { graph.startViewModel },
                        onOpenLibrary = { backStack.add(LibraryRoute) },
                    )
                }

                entry<LibraryRoute> {
                    LibraryScreen(viewModel = viewModel { (graph as LibraryGraph).libraryViewModel })
                }
            },
    )
}
