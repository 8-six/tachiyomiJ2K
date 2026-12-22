package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.manga.EntryGraph
import eu.kanade.tachiyomi.feature.manga.overlays.MergedSourcesSheet
import eu.kanade.tachiyomi.feature.manga.screens.EntryMerge
import eu.kanade.tachiyomi.source.local.LocalSource

/**
 * The details menu's merge entry: a merged work opens its sources sheet, any other work the merge search of [title].
 * Null for the local source, whose works J2K never merges.
 */
@Composable
internal fun rememberEntryMerge(
    route: EntryRoute,
    backStack: NavBackStack<NavKey>,
    title: () -> String,
    onSourcesOpen: () -> Unit,
): EntryMerge? {
    val latestTitle by rememberUpdatedState(title)
    val latestOnSourcesOpen by rememberUpdatedState(onSourcesOpen)

    return remember(route, backStack) {
        val isMerged = route.sourceId == MERGED_SOURCE_ID

        EntryMerge(
            isMerged = isMerged,
            onClick = {
                if (isMerged) {
                    latestOnSourcesOpen()
                } else {
                    backStack.add(MergeSearchRoute(sourceId = route.sourceId, path = route.path, query = latestTitle()))
                }
            },
        ).takeIf { route.sourceId != LocalSource.ID }
    }
}

/** The merged sources sheet; after an unmerge the restored work takes the merged work's place. */
@Composable
internal fun MergedSourcesHost(
    graph: AppGraph,
    route: EntryRoute,
    backStack: NavBackStack<NavKey>,
    title: () -> String,
    onDismiss: () -> Unit,
) {
    MergedSourcesSheet(
        viewModel = viewModel { (graph as EntryGraph).mergedSourcesViewModelFactory.create(route.key()) },
        onDismiss = onDismiss,
        onRestore = { key ->
            onDismiss()
            backStack.remove(route)
            backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path))
        },
        onAddSource = {
            onDismiss()
            backStack.add(MergeSearchRoute(sourceId = route.sourceId, path = route.path, query = title()))
        },
    )
}
