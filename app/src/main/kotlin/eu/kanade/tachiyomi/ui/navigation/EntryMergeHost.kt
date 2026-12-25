package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.manga.EntryGraph
import eu.kanade.tachiyomi.feature.manga.overlays.MergedSourcesSheet
import eu.kanade.tachiyomi.feature.manga.screens.EntryMerge
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesViewModel
import eu.kanade.tachiyomi.source.local.LocalSource
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map

/**
 * The details menu's merge entry: a merged work opens its sources sheet, any other work the merge search of [title].
 * Null for the local source, whose works J2K never merges.
 */
@Composable
internal fun rememberEntryMerge(
    graph: AppGraph,
    route: EntryRoute,
    backStack: NavBackStack<NavKey>,
    title: () -> String,
    onSourcesOpen: () -> Unit,
): EntryMerge? {
    val latestTitle by rememberUpdatedState(title)
    val latestOnSourcesOpen by rememberUpdatedState(onSourcesOpen)

    val isMerged = route.sourceId == MERGED_SOURCE_ID
    val sourceNames = if (isMerged) mergedSourceNames(graph = graph, route = route) else ""

    return remember(route, backStack, sourceNames) {
        EntryMerge(
            isMerged = isMerged,
            sourceNames = sourceNames,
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

// The view model the sheet shows, so the header follows what the sheet changes.
@Composable
private fun mergedSourcesViewModel(
    graph: AppGraph,
    route: EntryRoute,
): MergedSourcesViewModel = viewModel { (graph as EntryGraph).mergedSourcesViewModelFactory.create(route.key()) }

@Composable
private fun mergedSourceNames(
    graph: AppGraph,
    route: EntryRoute,
): String {
    val state by mergedSourcesViewModel(graph = graph, route = route).state.collectAsStateWithLifecycle()

    return state.sourceNames
}

/** Runs [onRefresh] once a change made in the sheet reached the merged work, the sheet still open or not. */
@Composable
internal fun MergedSourcesEffect(
    graph: AppGraph,
    route: EntryRoute,
    onRefresh: () -> Unit,
) {
    if (route.sourceId != MERGED_SOURCE_ID) return

    val viewModel = mergedSourcesViewModel(graph = graph, route = route)
    val latestOnRefresh by rememberUpdatedState(onRefresh)

    LaunchedEffect(viewModel) {
        viewModel.state
            .map { state -> state.refreshCount }
            .distinctUntilChanged()
            .drop(1)
            .collect { latestOnRefresh() }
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
        viewModel = mergedSourcesViewModel(graph = graph, route = route),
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
        onOpen = { key ->
            onDismiss()
            backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path))
        },
    )
}
