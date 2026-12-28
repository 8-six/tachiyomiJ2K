package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first

private const val LOAD_MORE_THRESHOLD = 10

/**
 * Asks for older rows once the list nears its end, as J2K's endless Recents list. It asks again after each read,
 * which [readLimit] tells apart: a filter can leave the list no longer than it was.
 */
@Composable
internal fun RecentsLoadMoreEffect(
    listState: LazyListState,
    hasMore: Boolean,
    readLimit: Int,
    onLoadMore: () -> Unit,
) {
    val latestOnLoadMore by rememberUpdatedState(onLoadMore)

    LaunchedEffect(listState, hasMore, readLimit) {
        if (hasMore) {
            snapshotFlow {
                val info = listState.layoutInfo
                val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1

                last >= 0 && last >= info.totalItemsCount - LOAD_MORE_THRESHOLD
            }.first { isNearEnd -> isNearEnd }

            latestOnLoadMore()
        }
    }
}

/** For a page whose filter left nothing of what was read: goes on until something shows or nothing is left. */
@Composable
internal fun RecentsLoadMoreOnEmptyEffect(
    readLimit: Int,
    onLoadMore: () -> Unit,
) {
    SideEffect(readLimit) { onLoadMore() }
}
