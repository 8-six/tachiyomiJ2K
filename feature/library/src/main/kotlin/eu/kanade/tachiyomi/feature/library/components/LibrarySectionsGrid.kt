package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridItemScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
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
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.feature.library.state.LibraryDownloadAmount
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.UNCATEGORIZED_CATEGORY_ID
import eu.kanade.tachiyomi.feature.library.state.collapseEvent
import eu.kanade.tachiyomi.feature.library.state.layoutFor
import eu.kanade.tachiyomi.feature.library.state.sectionId
import eu.kanade.tachiyomi.feature.library.state.sortEvent

const val LIBRARY_GRID_TAG = "library_grid"

private const val HEADER_CONTENT_TYPE = "header"
private const val FOOTER_KEY = "footer"
private val GridPadding = 4.dp

// Composes, and so loads the covers of, a screenful past the one shown, and keeps half a screenful behind.
@OptIn(ExperimentalFoundationApi::class)
private val CoverWindow = LazyLayoutCacheWindow(aheadFraction = 1f, behindFraction = 0.5f)

/**
 * The library sections as the J2K list, uniform grid or staggered grid. Each section starts with
 * its header across the full width, and a folded one is its header alone.
 */
@Suppress("LongParameterList") // Model, callbacks, scroll state and padding are separate stable inputs.
@Composable
internal fun LibrarySectionsGrid(
    model: LibraryGridModel,
    actions: LibraryGridActions,
    modifier: Modifier = Modifier,
    scroller: LibraryScroller = rememberLibraryScroller(),
    contentPadding: PaddingValues = PaddingValues(scaled(GridPadding)),
    /** What comes after the last category. */
    footer: (@Composable () -> Unit)? = null,
) {
    val reorder = rememberLibraryReorderState(scroller)
    val gridModifier =
        modifier
            .testTag(LIBRARY_GRID_TAG)
            .onSizeChanged { size -> scroller.gridWidthPx = size.width }
            .libraryReorderIf(model.isReorderable, reorder, actions.onEvent)
    val isReduced = LocalReduceMotion.current
    val gridMotion =
        rememberLibraryGridMotion(
            gridSize = model.display.gridSize,
            sections = model.sections,
            isReduced = isReduced,
        )
    val items =
        remember(model, actions, reorder, gridMotion, footer) {
            LibraryGridItems(
                model = model,
                actions = actions,
                reorder = reorder,
                motion = gridMotion,
                footer = footer,
            )
        }

    val kind = model.scrollKind()

    SideEffect {
        scroller.kind = kind
        reorder.targets = items.dragTargets
        reorder.isSelecting = model.isSelecting
    }

    LibraryReorderAutoScroll(state = reorder, scroller = scroller)
    LibraryTopEffect(sections = model.sections.map { section -> section.sectionId() }, scroller = scroller)

    AnimatedContent(
        targetState = kind,
        transitionSpec = { tachiFadeThrough(isReduced) },
        label = "library layout",
    ) { currentKind ->
        items.Layout(kind = currentKind, scroller = scroller, contentPadding = contentPadding, modifier = gridModifier)
    }
}

private fun Modifier.libraryReorderIf(
    isReorderable: Boolean,
    reorder: LibraryReorderState,
    onEvent: (LibraryEvent) -> Unit,
): Modifier = if (isReorderable) libraryReorderGestures(state = reorder, onDrop = onEvent) else this

@Suppress("TooManyFunctions") // The three layouts draw the same headers and entries.
private class LibraryGridItems(
    private val model: LibraryGridModel,
    private val actions: LibraryGridActions,
    private val reorder: LibraryReorderState,
    private val motion: LibraryGridMotion,
    private val footer: (@Composable () -> Unit)?,
) {
    private val display = model.display
    private val onEvent = actions.onEvent

    val dragTargets: Map<Any, LibraryDragTarget> = if (model.isReorderable) model.dragTargets() else emptyMap()

    @Composable
    fun Layout(
        kind: LibraryScrollKind,
        scroller: LibraryScroller,
        contentPadding: PaddingValues,
        modifier: Modifier = Modifier,
    ) {
        val margin = gridMargin()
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

            scope.item(key = headerKey(sectionId), contentType = HEADER_CONTENT_TYPE) {
                Header(section = section, modifier = Modifier.movedMotion(this))
            }

            if (model.isRow(section)) {
                scope.item(key = rowKey(sectionId), contentType = LibraryLayout.ROW) {
                    CoverRow(section = section, margin = TachiTokens.CardMargin, modifier = Modifier.itemMotion(this))
                }
            } else if (!section.isCollapsed) {
                val entries = reorder.entriesOf(sectionId = sectionId, entries = section.entries)

                scope.itemsIndexed(
                    items = entries,
                    key = { _, entry -> libraryEntryKey(sectionId = sectionId, key = entry.key) },
                    contentType = { _, _ -> LibraryLayout.LIST },
                ) { index, entry ->
                    val itemKey = libraryEntryKey(sectionId = sectionId, key = entry.key)

                    ListEntry(
                        entry = entry,
                        itemKey = itemKey,
                        isFirst = index == 0,
                        isLast = index == entries.lastIndex,
                        modifier = Modifier.itemMotion(this, itemKey),
                    )
                }
            }
        }

        footer?.let { content ->
            scope.item(key = FOOTER_KEY) {
                Box(modifier = Modifier.movedMotion(this)) {
                    content()
                }
            }
        }
    }

    fun gridContent(scope: LazyGridScope) {
        model.sections.forEach { section ->
            val sectionId = section.sectionId()

            scope.item(
                key = headerKey(sectionId),
                span = { GridItemSpan(maxLineSpan) },
                contentType = HEADER_CONTENT_TYPE,
            ) {
                Header(section = section, modifier = Modifier.movedMotion(this))
            }

            if (model.isRow(section)) {
                scope.item(
                    key = rowKey(sectionId),
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = LibraryLayout.ROW,
                ) {
                    CoverRow(section = section, margin = gridMargin(), modifier = Modifier.itemMotion(this))
                }
            } else if (!section.isCollapsed) {
                val layout = display.layoutFor(sectionId)

                val entries = reorder.entriesOf(sectionId = sectionId, entries = section.entries)

                scope.itemsIndexed(
                    items = entries,
                    key = { _, entry -> libraryEntryKey(sectionId = sectionId, key = entry.key) },
                    span = { _, _ -> GridItemSpan(if (layout == LibraryLayout.LIST) maxLineSpan else 1) },
                    contentType = { _, _ -> layout },
                ) { index, entry ->
                    val itemKey = libraryEntryKey(sectionId = sectionId, key = entry.key)

                    if (layout == LibraryLayout.LIST) {
                        ListEntry(
                            entry = entry,
                            itemKey = itemKey,
                            isFirst = index == 0,
                            isLast = index == entries.lastIndex,
                            modifier = Modifier.itemMotion(this, itemKey),
                        )
                    } else {
                        GridEntry(
                            entry = entry,
                            itemKey = itemKey,
                            layout = layout,
                            modifier = Modifier.itemMotion(this, itemKey),
                        )
                    }
                }
            }
        }

        footer?.let { content ->
            scope.item(key = FOOTER_KEY, span = {
                GridItemSpan(maxLineSpan)
            }) {
                GridFooter(modifier = Modifier.movedMotion(this), content = content)
            }
        }
    }

    fun staggeredContent(scope: LazyStaggeredGridScope) {
        model.sections.forEach { section ->
            val sectionId = section.sectionId()

            scope.item(
                key = headerKey(sectionId),
                contentType = HEADER_CONTENT_TYPE,
                span = StaggeredGridItemSpan.FullLine,
            ) {
                Header(section = section, modifier = Modifier.movedMotion(this))
            }

            if (model.isRow(section)) {
                scope.item(
                    key = rowKey(sectionId),
                    contentType = LibraryLayout.ROW,
                    span = StaggeredGridItemSpan.FullLine,
                ) {
                    CoverRow(section = section, margin = gridMargin(), modifier = Modifier.itemMotion(this))
                }
            } else if (!section.isCollapsed) {
                val layout = display.layoutFor(sectionId)
                val isList = layout == LibraryLayout.LIST
                val entries = reorder.entriesOf(sectionId = sectionId, entries = section.entries)

                scope.itemsIndexed(
                    items = entries,
                    key = { _, entry -> libraryEntryKey(sectionId = sectionId, key = entry.key) },
                    contentType = { _, _ -> layout },
                    span = { _, _ ->
                        if (isList) StaggeredGridItemSpan.FullLine else StaggeredGridItemSpan.SingleLane
                    },
                ) { index, entry ->
                    val itemKey = libraryEntryKey(sectionId = sectionId, key = entry.key)

                    if (isList) {
                        ListEntry(
                            entry = entry,
                            itemKey = itemKey,
                            isFirst = index == 0,
                            isLast = index == entries.lastIndex,
                            modifier = Modifier.itemMotion(this, itemKey),
                        )
                    } else {
                        GridEntry(
                            entry = entry,
                            itemKey = itemKey,
                            layout = layout,
                            modifier = Modifier.itemMotion(this, itemKey),
                        )
                    }
                }
            }
        }

        footer?.let { content ->
            scope.item(key = FOOTER_KEY, span = StaggeredGridItemSpan.FullLine) {
                GridFooter(modifier = Modifier.movedMotion(this), content = content)
            }
        }
    }

    // Entries give way to a dragged one, which follows the finger.
    private fun placement(itemKey: String?): FiniteAnimationSpec<IntOffset>? =
        if (itemKey != null && reorder.isDragging && !reorder.isDragged(itemKey)) {
            motion.givingWay
        } else {
            motion.placement
        }

    private fun Modifier.itemMotion(
        scope: LazyItemScope,
        itemKey: String? = null,
    ): Modifier = with(scope) { animateItem(motion.fadeIn, placement(itemKey), motion.coverFadeOut) }

    private fun Modifier.itemMotion(
        scope: LazyGridItemScope,
        itemKey: String? = null,
    ): Modifier = with(scope) { animateItem(motion.fadeIn, placement(itemKey), motion.coverFadeOut) }

    private fun Modifier.itemMotion(
        scope: LazyStaggeredGridItemScope,
        itemKey: String? = null,
    ): Modifier = with(scope) { animateItem(motion.fadeIn, placement(itemKey), motion.coverFadeOut) }

    private fun Modifier.movedMotion(scope: LazyItemScope): Modifier =
        with(scope) { animateItem(fadeInSpec = null, placementSpec = motion.placement, fadeOutSpec = null) }

    private fun Modifier.movedMotion(scope: LazyGridItemScope): Modifier =
        with(scope) { animateItem(fadeInSpec = null, placementSpec = motion.placement, fadeOutSpec = null) }

    private fun Modifier.movedMotion(scope: LazyStaggeredGridItemScope): Modifier =
        with(scope) { animateItem(fadeInSpec = null, placementSpec = motion.placement, fadeOutSpec = null) }

    @Composable
    private fun Header(
        section: LibrarySection,
        modifier: Modifier = Modifier,
    ) {
        val title = librarySectionTitle(section.key, section.title)
        val isUpdatable = !model.isScoped && section.key != LibraryGroupKey.All
        val onUpdate =
            { onEvent(LibraryEvent.SectionUpdateRequested(section = section.key, name = title)) }
                .takeIf { isUpdatable && !model.isSelecting }

        val switcher = model.switcher
        var opened by remember { mutableStateOf(LibraryHeaderMenu.NONE) }
        val close = { opened = LibraryHeaderMenu.NONE }
        val onFold = section.collapseEvent().takeUnless { model.isScoped }?.let { fold -> { onEvent(fold) } }

        // With one category shown, the swipe goes to another one.
        val onSwipe = onUpdate.takeIf { model.sections.size > 1 }

        LibrarySwipeHeader(onUpdate = onSwipe, onOtherSwipe = actions.onSwipeToNext, modifier = modifier) {
            LibrarySectionHeader(
                section = section,
                onToggleCollapse = { opened = LibraryHeaderMenu.CATEGORIES }.takeIf { switcher != null } ?: onFold,
                isPicker = switcher != null,
                onUpdate = onUpdate,
                onSortClick = { opened = LibraryHeaderMenu.SORT },
                onSelectClick =
                    { onEvent(LibraryEvent.SectionSelectionToggled(section.key)) }
                        .takeIf { model.isSelecting && !section.isCollapsed && section.entries.isNotEmpty() },
                isSelected =
                    section.entries.isNotEmpty() && section.entries.all { entry -> entry.key in model.selectedKeys },
                modifier = Modifier.fillMaxWidth(),
                titleMenu = {
                    if (switcher != null) {
                        LibraryCategoryMenu(
                            switcher = switcher,
                            isExpanded = opened == LibraryHeaderMenu.CATEGORIES,
                            onPick = { id -> onEvent(LibraryEvent.CategorySelected(id)) },
                            onDismiss = close,
                        )
                    }
                },
                sortMenu = {
                    if (opened == LibraryHeaderMenu.SORT) SortMenu(section, onDismiss = close)
                },
            )
        }
    }

    @Composable
    private fun SortMenu(
        section: LibrarySection,
        onDismiss: () -> Unit,
    ) {
        LibrarySortMenu(
            sorting = section.sorting,
            isDynamic = section.isDynamic(),
            onSortPick = { sort -> onEvent(section.sortEvent(sort)) },
            onDismiss = onDismiss,
        )
    }

    // One row of covers in the place of the grid. [margin] is the room the list keeps at its sides.
    @Composable
    private fun CoverRow(
        section: LibrarySection,
        margin: Dp,
        modifier: Modifier = Modifier,
    ) {
        LibraryCoverRow(
            entries = section.entries,
            listMargin = margin,
            edge = gridMargin(),
            modifier = modifier,
        ) { entry, entryModifier ->
            GridEntry(
                entry = entry,
                itemKey = libraryEntryKey(sectionId = section.sectionId(), key = entry.key),
                layout = LibraryLayout.ROW,
                modifier = entryModifier,
            )
        }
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
        val isDownloadable = !model.isSelecting && entry.unreadCount > 0

        LibrarySwipeEntry(
            onDownload = { items.downloadNext(entry.key) }.takeIf { isDownloadable },
            onOtherSwipe = { items.actions.onSwipeToNext() },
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
        ) {
            LibraryListItem(
                entry = entry,
                onClick = { items.click(entry.key) },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    items.longClick(key = entry.key, itemKey = itemKey)
                },
                isOutlined = display.isOutlineOnCovers,
                isSourceBadgeShown = display.isSourceBadgeShown,
                isSelected = entry.key in model.selectedKeys,
                modifier = Modifier.background(tachiCardColor()),
            )
        }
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

        Box(modifier = modifier) {
            LibraryGridItem(
                entry = entry,
                layout = layout,
                onClick = { items.click(entry.key) },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    items.longClick(key = entry.key, itemKey = itemKey)
                },
                modifier =
                    Modifier.libraryDraggedItem(
                        state = reorder,
                        itemKey = itemKey,
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                coverAspectRatio =
                    coverAspectRatio(
                        storedRatio = ratio,
                        isUniform = display.isUniformGrid || layout == LibraryLayout.ROW,
                    ),
                isOutlined = display.isOutlineOnCovers,
                isSourceBadgeShown = display.isSourceBadgeShown,
                isAuthorShown = display.isCompactGridAuthors,
                isSelected = entry.key in model.selectedKeys,
            )
        }
    }

    // While entries are picked a tap picks or drops one instead of opening it.
    private fun click(key: WorkKey) {
        if (model.isSelecting) onEvent(LibraryEvent.EntrySelectionToggled(key)) else actions.onEntryClick(key)
    }

    // A long press starts to pick, and while picking it picks the range up to the entry, as in J2K. An entry that the
    // same press can drag waits for the finger to lift.
    private fun longClick(
        key: WorkKey,
        itemKey: String,
    ) {
        when {
            model.isSelecting -> onEvent(LibraryEvent.EntryRangeSelected(key))
            !reorder.isPressed || itemKey !in reorder.targets -> onEvent(LibraryEvent.EntrySelectionToggled(key))
        }
    }

    private fun downloadNext(key: WorkKey) {
        onEvent(LibraryEvent.SelectionDownloaded(amount = LibraryDownloadAmount.NEXT, keys = setOf(key)))
    }
}

// The covers, not their tiles, stand at the screen's margin.
@Composable
@ReadOnlyComposable
private fun gridMargin(): Dp = TachiTokens.ListHorizontalMargin - scaled(CoverGap) / 2

private fun rowKey(sectionId: String): String = "r:$sectionId"

private fun headerKey(sectionId: String): String = "h:$sectionId"

// Only a category sorted by hand keeps the order of a drag.
private fun LibraryGridModel.dragTargets(): Map<Any, LibraryDragTarget> =
    buildMap {
        for (section in sections) {
            val categoryId =
                (section.key as? LibraryGroupKey.Category)?.let { key -> key.category?.id ?: UNCATEGORIZED_CATEGORY_ID }

            val isManual = section.sorting.sort == LibrarySort.DRAG_AND_DROP
            val isDraggable = isManual && !section.isCollapsed && !isRow(section)

            if (categoryId != null && isDraggable) {
                val sectionId = section.sectionId()
                val reorderSection =
                    LibraryDragTarget.Section(sectionId = sectionId, categoryId = categoryId, entries = section.entries)

                for (entry in section.entries) {
                    put(reorderSection.itemKey(entry.key), LibraryDragTarget(section = reorderSection, entry = entry))
                }
            }
        }
    }

// A grid starts closer to the edge than the cards of a list.
@Composable
private fun GridFooter(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.padding(horizontal = TachiTokens.CardMargin - gridMargin())) { content() }
}
