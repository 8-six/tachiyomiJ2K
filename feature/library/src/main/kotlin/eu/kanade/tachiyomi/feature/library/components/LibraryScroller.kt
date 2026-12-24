package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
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

    /** The width the grid takes on screen, for the display options to say how many columns it has; 0 until measured. */
    var gridWidthPx by mutableIntStateOf(0)

    val firstVisibleItemIndex: Int
        get() =
            when (kind) {
                LibraryScrollKind.LIST -> list.firstVisibleItemIndex
                LibraryScrollKind.GRID -> grid.firstVisibleItemIndex
                LibraryScrollKind.STAGGERED -> staggered.firstVisibleItemIndex
            }

    /** Bounds of the items on screen, in the grid's own coordinates, content padding included. */
    val visibleItems: List<LibraryVisibleItem>
        get() =
            when (kind) {
                LibraryScrollKind.LIST -> {
                    val info = list.layoutInfo
                    val width = info.viewportSize.width

                    info.visibleItemsInfo.map { item ->
                        val top = item.offset - info.viewportStartOffset

                        LibraryVisibleItem(
                            key = item.key,
                            bounds = IntRect(left = 0, top = top, right = width, bottom = top + item.size),
                        )
                    }
                }

                LibraryScrollKind.GRID -> {
                    val info = grid.layoutInfo

                    info.visibleItemsInfo.map { item ->
                        LibraryVisibleItem(
                            key = item.key,
                            bounds = IntRect(item.offset.withMainStart(info.viewportStartOffset), item.size),
                        )
                    }
                }

                LibraryScrollKind.STAGGERED -> {
                    val info = staggered.layoutInfo

                    info.visibleItemsInfo.map { item ->
                        LibraryVisibleItem(
                            key = item.key,
                            bounds = IntRect(item.offset.withMainStart(info.viewportStartOffset), item.size),
                        )
                    }
                }
            }

    val viewportHeight: Int
        get() =
            when (kind) {
                LibraryScrollKind.LIST -> list.layoutInfo.viewportSize.height
                LibraryScrollKind.GRID -> grid.layoutInfo.viewportSize.height
                LibraryScrollKind.STAGGERED -> staggered.layoutInfo.viewportSize.height
            }

    val isBackwardScrollable: Boolean
        get() =
            when (kind) {
                LibraryScrollKind.LIST -> list.canScrollBackward
                LibraryScrollKind.GRID -> grid.canScrollBackward
                LibraryScrollKind.STAGGERED -> staggered.canScrollBackward
            }

    val isForwardScrollable: Boolean
        get() =
            when (kind) {
                LibraryScrollKind.LIST -> list.canScrollForward
                LibraryScrollKind.GRID -> grid.canScrollForward
                LibraryScrollKind.STAGGERED -> staggered.canScrollForward
            }

    val lastIndex: Int
        get() =
            when (kind) {
                LibraryScrollKind.LIST -> list.layoutInfo.totalItemsCount
                LibraryScrollKind.GRID -> grid.layoutInfo.totalItemsCount
                LibraryScrollKind.STAGGERED -> staggered.layoutInfo.totalItemsCount
            } - 1

    val isScrolling: Boolean
        get() =
            when (kind) {
                LibraryScrollKind.LIST -> list.isScrollInProgress
                LibraryScrollKind.GRID -> grid.isScrollInProgress
                LibraryScrollKind.STAGGERED -> staggered.isScrollInProgress
            }

    suspend fun scrollBy(pixels: Float) {
        when (kind) {
            LibraryScrollKind.LIST -> list.scrollBy(pixels)
            LibraryScrollKind.GRID -> grid.scrollBy(pixels)
            LibraryScrollKind.STAGGERED -> staggered.scrollBy(pixels)
        }
    }

    /** Puts [index] at the top from the next layout on, whichever of the lists that is. */
    fun startAt(index: Int) {
        list.requestScrollToItem(index)
        grid.requestScrollToItem(index)
        staggered.requestScrollToItem(index)
    }

    suspend fun scrollTo(index: Int) {
        when (kind) {
            LibraryScrollKind.LIST -> list.animateScrollToItem(index)
            LibraryScrollKind.GRID -> grid.animateScrollToItem(index)
            LibraryScrollKind.STAGGERED -> staggered.animateScrollToItem(index)
        }
    }
}

// Lazy offsets start after the top content padding; pointer positions start at the grid's edge.
private fun IntOffset.withMainStart(viewportStartOffset: Int): IntOffset = copy(y = y - viewportStartOffset)

@Composable
internal fun rememberLibraryScroller(): LibraryScroller {
    val list = rememberLazyListState()
    val grid = rememberLazyGridState()
    val staggered = rememberLazyStaggeredGridState()

    return remember(list, grid, staggered) { LibraryScroller(list = list, grid = grid, staggered = staggered) }
}

internal fun LibraryGridModel.scrollKind(): LibraryScrollKind =
    when {
        // Each category keeps its own layout, so one grid holds them all: a list category spans the row.
        display.isLayoutPerCategory -> LibraryScrollKind.GRID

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
