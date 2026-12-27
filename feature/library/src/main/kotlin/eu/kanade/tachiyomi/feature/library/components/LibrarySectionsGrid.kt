package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFadeThrough
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiCardShape
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.UNCATEGORIZED_CATEGORY_ID
import eu.kanade.tachiyomi.feature.library.state.collapseEvent
import eu.kanade.tachiyomi.feature.library.state.isUpdatedBy
import eu.kanade.tachiyomi.feature.library.state.layoutFor
import eu.kanade.tachiyomi.feature.library.state.sectionId

const val LIBRARY_GRID_TAG = "library_grid"

private const val HEADER_CONTENT_TYPE = "header"
private val GridPadding = 4.dp

// Composes, and so loads the covers of, a screenful past the one shown, and keeps half a screenful behind.
@OptIn(ExperimentalFoundationApi::class)
private val CoverWindow = LazyLayoutCacheWindow(aheadFraction = 1f, behindFraction = 0.5f)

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
    contentPadding: PaddingValues = PaddingValues(scaled(GridPadding)),
    onSortClick: ((LibrarySection) -> Unit)? = null,
    readingTransitionKey: (WorkKey) -> String? = { null },
) {
    val reorder = rememberLibraryReorderState(scroller)
    val gridModifier =
        modifier
            .testTag(LIBRARY_GRID_TAG)
            .onSizeChanged { size -> scroller.gridWidthPx = size.width }
            .libraryReorderIf(model.isReorderable, reorder, onEvent)
    val isRearranging =
        isGridRearranging(
            gridSize = model.display.gridSize,
            folded =
                model.sections
                    .filter { section -> section.isCollapsed }
                    .joinToString { section -> section.sectionId() },
        )
    val items =
        remember(model, onEntryClick, onEvent, onSortClick, reorder, isRearranging, readingTransitionKey) {
            LibraryGridItems(
                model = model,
                onEntryClick = onEntryClick,
                onEvent = onEvent,
                onSortClick = onSortClick,
                reorder = reorder,
                isRearranging = isRearranging,
                readingTransitionKey = readingTransitionKey,
            )
        }

    val kind = model.scrollKind()

    SideEffect {
        scroller.kind = kind
        reorder.targets = items.dragTargets
        reorder.isSelecting = model.isSelecting
    }

    LibraryReorderAutoScroll(state = reorder, scroller = scroller)

    val isReduced = LocalReduceMotion.current

    AnimatedContent(
        targetState = kind,
        transitionSpec = { tachiFadeThrough(isReduced) },
        label = "library layout",
    ) { currentKind ->
        items.Layout(kind = currentKind, scroller = scroller, contentPadding = contentPadding, modifier = gridModifier)
    }
}

// True from the composition that changes the columns or the folded categories until the grid has laid them out.
@Composable
private fun isGridRearranging(
    gridSize: Float,
    folded: String,
): Boolean {
    val arrangement = gridSize to folded
    var settled by remember { mutableStateOf(arrangement) }

    LaunchedEffect(arrangement) {
        withFrameNanos { }
        withFrameNanos { }
        settled = arrangement
    }

    return settled != arrangement
}

private fun Modifier.libraryReorderIf(
    isReorderable: Boolean,
    reorder: LibraryReorderState,
    onEvent: (LibraryEvent) -> Unit,
): Modifier = if (isReorderable) libraryReorderGestures(state = reorder, onDrop = onEvent) else this

@Suppress("LongParameterList") // The grid's model, gestures and shared transition callback.
private class LibraryGridItems(
    private val model: LibraryGridModel,
    private val onEntryClick: (WorkKey) -> Unit,
    private val onEvent: (LibraryEvent) -> Unit,
    private val onSortClick: ((LibrarySection) -> Unit)?,
    private val reorder: LibraryReorderState,
    // While the grid changes its columns or a category folds, everything jumps to its place at once, as J2K's
    // list does: covers that slide would fly over each other, or under a header that does not slide with them.
    private val isRearranging: Boolean,
    private val readingTransitionKey: (WorkKey) -> String?,
) {
    private val display = model.display

    private val motion
        @ReadOnlyComposable
        @Composable
        get() = MaterialTheme.motionScheme

    val dragTargets: Map<Any, LibraryDragTarget> = if (model.isReorderable) model.dragTargets() else emptyMap()

    @Composable
    fun Layout(
        kind: LibraryScrollKind,
        scroller: LibraryScroller,
        contentPadding: PaddingValues,
        modifier: Modifier = Modifier,
    ) {
        // The covers, not their tiles, stand at the screen's margin.
        val margin = TachiTokens.ListHorizontalMargin - scaled(CoverGap) / 2
        val gridPadding =
            PaddingValues(
                start = margin,
                top = contentPadding.calculateTopPadding(),
                end = margin,
                bottom = contentPadding.calculateBottomPadding(),
            )
        val sidePadding = margin * 2

        CompositionLocalProvider(LocalCoverSizeKey provides display.gridSize) {
            when (kind) {
                LibraryScrollKind.LIST -> {
                    LazyColumn(
                        modifier = modifier,
                        state = scroller.list,
                        contentPadding =
                            PaddingValues(
                                start = TachiTokens.CardMargin,
                                top = contentPadding.calculateTopPadding(),
                                end = TachiTokens.CardMargin,
                                bottom = contentPadding.calculateBottomPadding(),
                            ),
                        cacheWindow = CoverWindow,
                    ) {
                        listContent(this)
                    }
                }

                LibraryScrollKind.STAGGERED -> {
                    val columns =
                        remember(display.gridSize, sidePadding) { LibraryStaggeredCells(display.gridSize, sidePadding) }

                    LazyVerticalStaggeredGrid(
                        columns = columns,
                        modifier = modifier,
                        state = scroller.staggered,
                        contentPadding = gridPadding,
                    ) {
                        staggeredContent(this)
                    }
                }

                LibraryScrollKind.GRID -> {
                    val columns =
                        remember(display.gridSize, sidePadding) { LibraryGridCells(display.gridSize, sidePadding) }

                    LazyVerticalGrid(
                        columns = columns,
                        modifier = modifier,
                        state = scroller.grid,
                        contentPadding = gridPadding,
                        cacheWindow = CoverWindow,
                    ) {
                        gridContent(this)
                    }
                }
            }
        }
    }

    fun listContent(scope: LazyListScope) {
        model.sections.forEach { section ->
            val sectionId = section.sectionId()

            if (model.isHeaderShown) {
                scope.item(key = headerKey(sectionId), contentType = HEADER_CONTENT_TYPE) { Header(section) }
            }

            if (!section.isCollapsed) {
                val entries = reorder.entriesOf(sectionId = sectionId, entries = section.entries)

                scope.itemsIndexed(
                    items = entries,
                    key = { _, entry -> libraryEntryKey(sectionId = sectionId, key = entry.key) },
                    contentType = { _, _ -> LibraryLayout.LIST },
                ) { index, entry ->
                    val itemKey = libraryEntryKey(sectionId = sectionId, key = entry.key)

                    val placed =
                        Modifier.animateItem(
                            fadeInSpec = fadeIn(),
                            // A removed cover leaves at once: fading, it would lie under what takes its place.
                            fadeOutSpec = null,
                            placementSpec = placement(itemKey),
                        )

                    ListEntry(
                        entry = entry,
                        itemKey = itemKey,
                        isFirst = index == 0,
                        isLast = index == entries.lastIndex,
                        modifier = placed,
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
                val layout = display.layoutFor(sectionId)

                val entries = reorder.entriesOf(sectionId = sectionId, entries = section.entries)

                scope.itemsIndexed(
                    items = entries,
                    key = { _, entry -> libraryEntryKey(sectionId = sectionId, key = entry.key) },
                    span = { _, _ -> GridItemSpan(if (layout == LibraryLayout.LIST) maxLineSpan else 1) },
                    contentType = { _, _ -> layout },
                ) { index, entry ->
                    val itemKey = libraryEntryKey(sectionId = sectionId, key = entry.key)
                    val placed =
                        Modifier.animateItem(
                            fadeInSpec = fadeIn(),
                            // A removed cover leaves at once: fading, it would lie under what takes its place.
                            fadeOutSpec = null,
                            placementSpec = placement(itemKey),
                        )

                    if (layout == LibraryLayout.LIST) {
                        ListEntry(
                            entry = entry,
                            itemKey = itemKey,
                            isFirst = index == 0,
                            isLast = index == entries.lastIndex,
                            modifier = placed,
                        )
                    } else {
                        GridEntry(entry = entry, itemKey = itemKey, layout = layout, modifier = placed)
                    }
                }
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
                    items = reorder.entriesOf(sectionId = sectionId, entries = section.entries),
                    key = { entry -> libraryEntryKey(sectionId = sectionId, key = entry.key) },
                    contentType = { display.layout },
                ) { entry ->
                    val itemKey = libraryEntryKey(sectionId = sectionId, key = entry.key)

                    GridEntry(
                        entry = entry,
                        itemKey = itemKey,
                        modifier =
                            Modifier.animateItem(
                                fadeInSpec = fadeIn(),
                                // A removed cover leaves at once: fading, it would lie under what takes its place.
                                fadeOutSpec = null,
                                placementSpec = placement(itemKey),
                            ),
                    )
                }
            }
        }
    }

    @Composable
    private fun Header(section: LibrarySection) {
        val event = section.collapseEvent().takeUnless { model.isScoped }
        val isUpdatable = !model.isScoped && section.key != LibraryGroupKey.All && model.sections.size > 1
        val title = librarySectionTitle(section.key, section.title)

        val onUpdate =
            { onEvent(LibraryEvent.SectionUpdateRequested(section = section.key, name = title)) }
                .takeIf { isUpdatable }

        val switcher = model.switcher
        var isPicking by remember { mutableStateOf(false) }

        val manage = { onEvent(section.manageEvent()) }
        val tip = rememberEditCategoryTip()

        LibrarySwipeHeader(
            isEnabled = !model.isSelecting && !model.isScoped,
            onUpdate = onUpdate,
            onEditCategories = manage,
        ) {
            LibrarySectionHeader(
                section = section,
                isItemCountShown = display.isCategoryItemCountShown,
                onToggleCollapse =
                    if (switcher != null) {
                        { isPicking = true }
                    } else {
                        event?.let { toggle ->
                            foldAction(toggle = toggle, display = model.display, tip = tip, onEvent = onEvent)
                        }
                    },
                isPicker = switcher != null,
                onTitleLongClick =
                    manage
                        .takeIf { section.key is LibraryGroupKey.Category && !model.isScoped },
                titleTip = tip,
                onSortClick = onSortClick?.let { open -> { open(section) } },
                onSelectClick =
                    { onEvent(LibraryEvent.SectionSelectionToggled(section.key)) }
                        .takeIf { model.isSelecting && !section.isCollapsed && section.entries.isNotEmpty() },
                isSelected =
                    section.entries.isNotEmpty() && section.entries.all { entry -> entry.key in model.selectedKeys },
                // As in J2K, a lone section has no refresh: the pull already updates it.
                onUpdateClick =
                    { onEvent(LibraryEvent.SectionUpdateRequested(section = section.key, name = title)) }
                        .takeIf {
                            isUpdatable && !model.isSelecting && !model.display.isCategoryUpdateButtonHidden
                        },
                isUpdating = section.isUpdatedBy(model.runningUpdate),
                modifier = Modifier.fillMaxWidth(),
            )

            if (switcher != null) {
                LibraryCategoryMenu(
                    switcher = switcher,
                    isExpanded = isPicking,
                    isItemCountShown = display.isCategoryItemCountShown,
                    onPick = { id -> onEvent(LibraryEvent.CategorySelected(id)) },
                    onDismiss = { isPicking = false },
                )
            }
        }
    }

    @ReadOnlyComposable
    @Composable
    private fun fadeIn(): FiniteAnimationSpec<Float>? = if (isRearranging) null else motion.defaultEffectsSpec()

    // Other entries slide to their new places fast during a drag; the dragged one follows the finger.
    @Composable
    private fun placement(itemKey: String): FiniteAnimationSpec<IntOffset>? =
        when {
            isRearranging -> null
            reorder.isDragging && !reorder.isDragged(itemKey) -> motion.fastSpatialSpec()
            else -> motion.defaultSpatialSpec()
        }

    @Composable
    private fun ListEntry(
        entry: LibraryEntryItem,
        itemKey: String,
        isFirst: Boolean,
        isLast: Boolean,
        modifier: Modifier = Modifier,
    ) {
        val haptics = LocalHapticFeedback.current
        // The callbacks read the holder when they run, so a new model does not by itself recompose every entry.
        val items by rememberUpdatedState(this)

        LibraryListItem(
            entry = entry,
            onClick = { items.click(entry.key) },
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                items.longClick(entry.key)
            },
            isOutlined = display.isOutlineOnCovers,
            isSourceBadgeShown = display.isSourceBadgeShown,
            isSelected = entry.key in model.selectedKeys,
            modifier =
                modifier
                    .libraryDraggedItem(
                        state = reorder,
                        itemKey = itemKey,
                        shape = tachiCardShape(isFirst = isFirst, isLast = isLast),
                        color = tachiCardColor(),
                    )
                    // The lazy layout already keeps the room at the sides, for the headers too.
                    .tachiCardRow(isFirst = isFirst, isLast = isLast, margin = 0.dp),
        )
    }

    @Composable
    private fun GridEntry(
        entry: LibraryEntryItem,
        itemKey: String,
        modifier: Modifier = Modifier,
        layout: LibraryLayout = display.layout,
    ) {
        val ratio = entry.id?.let(model.coverRatios::get)
        val haptics = LocalHapticFeedback.current
        val items by rememberUpdatedState(this)

        LibraryGridItem(
            entry = entry,
            layout = layout,
            onClick = { items.click(entry.key) },
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                items.longClick(entry.key)
            },
            modifier =
                modifier.libraryDraggedItem(
                    state = reorder,
                    itemKey = itemKey,
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            coverAspectRatio = coverAspectRatio(storedRatio = ratio, isUniform = display.isUniformGrid),
            isOutlined = display.isOutlineOnCovers,
            isSourceBadgeShown = display.isSourceBadgeShown,
            isAuthorShown = display.isCompactGridAuthors,
            isSelected = entry.key in model.selectedKeys,
            isStartReadingShown = !display.isStartReadingHidden && !model.isSelecting,
            onStartReading = { items.onEvent(LibraryEvent.StartReadingClicked(entry.key)) },
            startReadingTransitionKey = items.readingTransitionKey(entry.key),
        )
    }

    // While entries are picked a tap picks or drops one instead of opening it.
    private fun click(key: WorkKey) {
        if (model.isSelecting) onEvent(LibraryEvent.EntrySelectionToggled(key)) else onEntryClick(key)
    }

    // J2K: a long press starts the selection, and while selecting it picks the range up to the entry.
    private fun longClick(key: WorkKey) {
        onEvent(
            if (model.isSelecting) LibraryEvent.EntryRangeSelected(key) else LibraryEvent.EntrySelectionToggled(key),
        )
    }
}

private fun headerKey(sectionId: String): String = "h:$sectionId"

// Categories keep a manual order; the dynamic groups do not.
private fun LibraryGridModel.dragTargets(): Map<Any, LibraryDragTarget> =
    buildMap {
        for (section in sections) {
            val categoryId =
                (section.key as? LibraryGroupKey.Category)?.let { key -> key.category?.id ?: UNCATEGORIZED_CATEGORY_ID }

            if (categoryId != null && !section.isCollapsed) {
                val sectionId = section.sectionId()
                val reorderSection =
                    LibraryDragTarget.Section(sectionId = sectionId, categoryId = categoryId, entries = section.entries)

                for (entry in section.entries) {
                    put(reorderSection.itemKey(entry.key), LibraryDragTarget(section = reorderSection, entry = entry))
                }
            }
        }
    }

// The default category and the dynamic groups have no dialog of their own.
private fun LibrarySection.manageEvent(): LibraryEvent =
    (key as? LibraryGroupKey.Category)?.category?.let { category -> LibraryEvent.EditCategoryClicked(category.id) }
        ?: LibraryEvent.EditCategoriesClicked
