package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.feature.recents.RecentsGraph
import eu.kanade.tachiyomi.feature.recents.screens.HistoryScreen
import eu.kanade.tachiyomi.feature.recents.screens.RecentsLinks
import eu.kanade.tachiyomi.feature.recents.screens.RecentsScreen
import eu.kanade.tachiyomi.feature.recents.screens.UpcomingScreen

internal fun EntryProviderScope<NavKey>.recentsEntries(
    graph: RecentsGraph,
    backStack: NavBackStack<NavKey>,
    onBack: () -> Unit,
    overflowItems: @Composable (onDismiss: () -> Unit) -> Unit,
) {
    val links =
        RecentsLinks(
            onWork = { work -> backStack.add(entryRoute(work = work)) },
            onChapter = { work, chapterPath ->
                val entry = EntryRoute(sourceId = work.key.sourceId, path = work.key.path)

                backStack.add(readerRoute(route = entry, chapterPath = chapterPath, kind = work.kind))
            },
            onUpcoming = { backStack.add(UpcomingRoute) },
            onHistory = { backStack.add(HistoryRoute) },
            onDownloads = { backStack.add(DownloadsRoute) },
            overflowItems = overflowItems,
        )

    entry<RecentsRoute>(metadata = TabPageMetadata) {
        RecentsScreen(
            viewModel = viewModel { graph.recentsViewModel },
            links = links,
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<HistoryRoute> {
        HistoryScreen(
            viewModel = viewModel { graph.historyViewModel },
            links = links,
            onBack = onBack,
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<UpcomingRoute> {
        UpcomingScreen(
            viewModel = viewModel { graph.upcomingViewModel },
            onWorkClick = links.onWork,
            onBack = onBack,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
