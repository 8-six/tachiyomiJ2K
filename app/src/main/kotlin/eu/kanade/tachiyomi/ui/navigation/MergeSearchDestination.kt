package eu.kanade.tachiyomi.ui.navigation

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.browse.BrowseGraph
import eu.kanade.tachiyomi.feature.browse.components.GlobalSearchPick
import eu.kanade.tachiyomi.feature.browse.screens.GlobalSearchScreen
import eu.kanade.tachiyomi.feature.manga.EntryGraph
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.components.MergePickBar
import eu.kanade.tachiyomi.feature.manga.state.MergePickViewModel
import kotlinx.coroutines.flow.mapNotNull

/**
 * The global search with J2K's merge pick, of several works at once: the picked results merge into the route's work,
 * and the merged work takes the work's place in the back stack. A source opens as in the plain search.
 */
@Composable
internal fun MergeSearchDestination(
    graph: AppGraph,
    route: MergeSearchRoute,
    backStack: NavBackStack<NavKey>,
    modifier: Modifier = Modifier,
    pickViewModel: MergePickViewModel =
        viewModel {
            (graph as EntryGraph).mergedSourcesViewModelFactory.createPick(WorkKey(route.sourceId, route.path))
        },
) {
    val context = LocalContext.current
    val latestBackStack by rememberUpdatedState(backStack)

    LaunchedEffect(pickViewModel) {
        pickViewModel.state
            .mapNotNull { state -> state.result }
            .collect { result ->
                pickViewModel.consumeResult()

                if (result.rejectedCount > 0) context.showRejected(result.rejectedCount)

                result.mergedKey?.let { merged ->
                    latestBackStack.removeLastOrNull()
                    val base = WorkKey(sourceId = route.sourceId, path = route.path)

                    latestBackStack.removeAll { page -> page.isFor(base) }
                    latestBackStack.add(EntryRoute(sourceId = merged.sourceId, path = merged.path))
                }
            }
    }

    val picks by pickViewModel.state.collectAsStateWithLifecycle()

    GlobalSearchScreen(
        viewModel = viewModel { (graph as BrowseGraph).globalSearchViewModelFactory.create(route.query) },
        onBack = { backStack.removeLastOrNull() },
        onEntryClick = pickViewModel::toggle,
        onSourceClick = { source, search ->
            backStack.add(SourceRoute(sourceId = source.id, name = source.name, search = search))
        },
        onWebViewClick = { source, url ->
            backStack.add(WebViewRoute(url = url, sourceId = source.id, title = source.name))
        },
        modifier = modifier.fillMaxSize(),
        pick =
            GlobalSearchPick(
                picked = picks.picked.toSet(),
                merged = picks.members,
                base = WorkKey(sourceId = route.sourceId, path = route.path),
            ) {
                MergePickBar(
                    state = picks,
                    onMerge = pickViewModel::merge,
                    onClear = pickViewModel::clear,
                    onLeave = { backStack.removeLastOrNull() },
                )
            },
    )
}

private fun Context.showRejected(count: Int) {
    Toast
        .makeText(this, resources.getQuantityString(R.plurals.entry_merge_rejected, count, count), Toast.LENGTH_LONG)
        .show()
}
