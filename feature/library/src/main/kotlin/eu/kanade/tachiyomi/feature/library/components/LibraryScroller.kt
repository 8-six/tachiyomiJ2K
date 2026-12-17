package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout

/**
 * Scroll state for the library grid that does not change when the layout preference does. The
 * hopper and the search bar subtitle read the first visible item from it.
 */
@Stable
internal class LibraryScroller(
    val list: LazyListState,
    val grid: LazyGridState,
    val staggered: LazyStaggeredGridState,
) {
    var kind by mutableStateOf(LibraryScrollKind.GRID)

    val firstVisibleItemIndex: Int
        get() =
            when (kind) {
                LibraryScrollKind.LIST -> list.firstVisibleItemIndex
                LibraryScrollKind.GRID -> grid.firstVisibleItemIndex
                LibraryScrollKind.STAGGERED -> staggered.firstVisibleItemIndex
            }

    suspend fun scrollTo(index: Int) {
        when (kind) {
            LibraryScrollKind.LIST -> list.animateScrollToItem(index)
            LibraryScrollKind.GRID -> grid.animateScrollToItem(index)
            LibraryScrollKind.STAGGERED -> staggered.animateScrollToItem(index)
        }
    }
}

@Composable
internal fun rememberLibraryScroller(): LibraryScroller {
    val list = rememberLazyListState()
    val grid = rememberLazyGridState()
    val staggered = rememberLazyStaggeredGridState()

    return remember(list, grid, staggered) { LibraryScroller(list = list, grid = grid, staggered = staggered) }
}

internal fun LibraryGridModel.scrollKind(): LibraryScrollKind =
    when {
        display.layout == LibraryLayout.LIST -> LibraryScrollKind.LIST
        display.isStaggeredGrid && !display.isUniformGrid -> LibraryScrollKind.STAGGERED
        else -> LibraryScrollKind.GRID
    }

/**
 * Item index of each section header in the lazy layout, in section order, or an empty list when
 * the headers are hidden. A folded section takes only its header.
 */
internal fun LibraryGridModel.headerIndexes(): List<Int> {
    if (!isHeaderShown) return emptyList()

    var index = 0

    return sections.map { section ->
        val headerIndex = index

        index += 1 + if (section.isCollapsed) 0 else section.entries.size
        headerIndex
    }
}

/** Position in [headerIndexes] of the section that holds [firstVisibleItemIndex]. */
internal fun currentSectionPosition(
    headerIndexes: List<Int>,
    firstVisibleItemIndex: Int,
): Int = headerIndexes.indexOfLast { header -> header <= firstVisibleItemIndex }.coerceAtLeast(minimumValue = 0)
