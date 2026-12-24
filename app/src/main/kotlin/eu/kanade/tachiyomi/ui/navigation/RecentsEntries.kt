package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.ui.cover.CoverOrigins
import eu.kanade.tachiyomi.core.ui.cover.LocalSharedCoverSelection
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.recents.RecentsGraph
import eu.kanade.tachiyomi.feature.recents.screens.RecentsScreen
import eu.kanade.tachiyomi.ui.main.MainDestination

private const val RECENTS_PAGE = "recents"

// One content key and one content for every mode, so the display keeps the page when its mode changes.
internal fun EntryProviderScope<NavKey>.recentsEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    onViewPick: (MainDestination) -> Unit,
    onViewJump: (MainDestination) -> Unit,
) {
    val page: @Composable (NavKey) -> Unit = { route ->
        val covers = LocalSharedCoverSelection.current

        RecentsScreen(
            graph = graph as RecentsGraph,
            tab = recentsTabOf(route),
            onTabSelect = { tab -> onViewPick(tab.destination()) },
            onTabJump = { tab -> onViewJump(tab.destination()) },
            onWorkClick = { work ->
                val fallback = CoverOrigins.RECENTS
                val origin = covers?.originOf(work = work.key, fallback = fallback) ?: fallback

                backStack.add(entryRoute(work = work, coverOrigin = origin))
            },
            onChapterClick = { work, chapterPath ->
                val entry = EntryRoute(sourceId = work.key.sourceId, path = work.key.path)

                backStack.add(readerRoute(route = entry, chapterPath = chapterPath, kind = work.kind))
            },
            onDownloadsClick = { backStack.add(DownloadsRoute) },
            modifier = Modifier.fillMaxSize(),
            overflowItems = { onDismiss ->
                MainOverflowItems(graph = graph, backStack = backStack, onDismiss = onDismiss)
            },
        )
    }

    entry<RecentsRoute>(clazzContentKey = { RECENTS_PAGE }, metadata = TabPageMetadata, content = page)
    entry<HistoryRoute>(clazzContentKey = { RECENTS_PAGE }, metadata = TabPageMetadata, content = page)
    entry<UpdatesRoute>(clazzContentKey = { RECENTS_PAGE }, metadata = TabPageMetadata, content = page)
    entry<UpcomingRoute>(clazzContentKey = { RECENTS_PAGE }, metadata = TabPageMetadata, content = page)
}
