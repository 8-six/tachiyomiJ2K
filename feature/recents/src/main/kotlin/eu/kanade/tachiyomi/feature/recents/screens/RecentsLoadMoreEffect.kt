package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

private const val LOAD_MORE_THRESHOLD = 10

/** Asks for the next page once the list nears its end, as J2K's endless Recents list. */
@Composable
internal fun RecentsLoadMoreEffect(
    listState: LazyListState,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
) {
    val latestOnLoadMore by rememberUpdatedState(onLoadMore)

    LaunchedEffect(listState, hasMore) {
        if (hasMore) {
            val nearEnd =
                snapshotFlow {
                    val info = listState.layoutInfo
                    val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0

                    last >= info.totalItemsCount - LOAD_MORE_THRESHOLD
                }

            val reached = nearEnd.distinctUntilChanged().filter { isNearEnd -> isNearEnd }

            reached.collect { latestOnLoadMore() }
        }
    }
}
