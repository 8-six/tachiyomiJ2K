package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.collapseEvent

const val LIBRARY_GRID_TAG = "library_grid"

private const val HEADER_CONTENT_TYPE = "header"
private val GridPadding = 4.dp

/**
 * The library sections as the J2K list, uniform grid or staggered grid. Each section starts with
 * its header across the full width, and a folded section shows only its header.
 */
@Suppress("LongParameterList") // Model, callbacks, scroll state and padding are separate stable inputs.
@Composable
internal fun LibrarySectionsGrid(
    model: LibraryGridModel,
    onEntryClick: (WorkKey) -> Unit,
    onEvent: (LibraryEvent) -> Unit,
    modifier: Modifier = Modifier,
    scroller: LibraryScroller = rememberLibraryScroller(),
    contentPadding: PaddingValues = PaddingValues(GridPadding),
    onSortClick: ((LibrarySection) -> Unit)? = null,
) {
    val display = model.display
    val gridModifier = modifier.testTag(LIBRARY_GRID_TAG)
    val items =
        remember(model, onEntryClick, onEvent, onSortClick) {
            LibraryGridItems(model = model, onEntryClick = onEntryClick, onEvent = onEvent, onSortClick = onSortClick)
        }

    val kind = model.scrollKind()

    SideEffect { scroller.kind = kind }

    when (kind) {
        LibraryScrollKind.LIST -> {
            LazyColumn(modifier = gridModifier, state = scroller.list, contentPadding = contentPadding) {
                items.listContent(this)
            }
        }

        LibraryScrollKind.STAGGERED -> {
            val columns = remember(display.gridSize) { LibraryStaggeredCells(display.gridSize) }

            LazyVerticalStaggeredGrid(
                columns = columns,
                modifier = gridModifier,
                state = scroller.staggered,
                contentPadding = contentPadding,
            ) {
                items.staggeredContent(this)
            }
        }

        LibraryScrollKind.GRID -> {
            val columns = remember(display.gridSize) { LibraryGridCells(display.gridSize) }

            LazyVerticalGrid(
                columns = columns,
                modifier = gridModifier,
                state = scroller.grid,
                contentPadding = contentPadding,
            ) {
                items.gridContent(this)
            }
        }
    }
}

private class LibraryGridItems(
    private val model: LibraryGridModel,
    private val onEntryClick: (WorkKey) -> Unit,
    private val onEvent: (LibraryEvent) -> Unit,
    private val onSortClick: ((LibrarySection) -> Unit)?,
) {
    private val display = model.display

    fun listContent(scope: LazyListScope) {
        model.sections.forEach { section ->
            val sectionId = section.sectionId()

            if (model.isHeaderShown) {
                scope.item(key = headerKey(sectionId), contentType = HEADER_CONTENT_TYPE) { Header(section) }
            }

            if (!section.isCollapsed) {
                scope.items(
                    items = section.entries,
                    key = { entry -> entryKey(sectionId, entry) },
                    contentType = { LibraryLayout.LIST },
                ) { entry ->
                    LibraryListItem(
                        entry = entry,
                        onClick = { onEntryClick(entry.key) },
                        isOutlined = display.isOutlineOnCovers,
                    )
                }
            }
        }
    }

    fun gridContent(scope: LazyGridScope) {
        model.sections.forEach { section ->
            val sectionId = section.sectionId()

            if (model.isHeaderShown) {
                scope.item(
                    key = headerKey(sectionId),
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = HEADER_CONTENT_TYPE,
                ) { Header(section) }
            }

            if (!section.isCollapsed) {
                scope.items(
                    items = section.entries,
                    key = { entry -> entryKey(sectionId, entry) },
                    contentType = { display.layout },
                ) { entry -> GridEntry(entry) }
            }
        }
    }

    fun staggeredContent(scope: LazyStaggeredGridScope) {
        model.sections.forEach { section ->
            val sectionId = section.sectionId()

            if (model.isHeaderShown) {
                scope.item(
                    key = headerKey(sectionId),
                    contentType = HEADER_CONTENT_TYPE,
                    span = StaggeredGridItemSpan.FullLine,
                ) { Header(section) }
            }

            if (!section.isCollapsed) {
                scope.items(
                    items = section.entries,
                    key = { entry -> entryKey(sectionId, entry) },
                    contentType = { display.layout },
                ) { entry -> GridEntry(entry) }
            }
        }
    }

    @Composable
    private fun Header(section: LibrarySection) {
        val event = section.collapseEvent()

        LibrarySectionHeader(
            section = section,
            isItemCountShown = display.isCategoryItemCountShown,
            onToggleCollapse = event?.let { toggle -> { onEvent(toggle) } },
            onSortClick = onSortClick?.let { open -> { open(section) } },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    @Composable
    private fun GridEntry(entry: LibraryEntryItem) {
        val ratio = entry.id?.let(model.coverRatios::get)

        LibraryGridItem(
            entry = entry,
            layout = display.layout,
            onClick = { onEntryClick(entry.key) },
            coverAspectRatio = coverAspectRatio(storedRatio = ratio, isUniform = display.isUniformGrid),
            isOutlined = display.isOutlineOnCovers,
            isAuthorShown = display.isCompactGridAuthors,
        )
    }
}

private fun LibrarySection.sectionId(): String = collapseKey ?: key.toString()

private fun headerKey(sectionId: String): String = "h:$sectionId"

private fun entryKey(
    sectionId: String,
    entry: LibraryEntryItem,
): String = "$sectionId|${entry.key.sourceId}|${entry.key.path}"
