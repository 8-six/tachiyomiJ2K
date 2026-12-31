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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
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
import eu.kanade.tachiyomi.feature.library.state.isUpdatedBy
import eu.kanade.tachiyomi.feature.library.state.layoutFor
import eu.kanade.tachiyomi.feature.library.state.sectionId
import eu.kanade.tachiyomi.feature.library.state.sortEvent
import eu.kanade.tachiyomi.feature.library.state.withLayout
import kotlinx.coroutines.flow.first

const val LIBRARY_GRID_TAG = "library_grid"

private const val HEADER_CONTENT_TYPE = "header"
private const val FOOTER_KEY = "footer"
private val GridPadding = 4.dp

// Composes, and so loads the covers of, a screenful past the one shown, and keeps half a screenful behind.
@OptIn(ExperimentalFoundationApi::class)
private val CoverWindow = LazyLayoutCacheWindow(aheadFraction = 1f, behindFraction = 0.5f)

/**
 * The library sections as the J2K list, uniform grid or staggered grid. Each section starts with
 * its header across the full width, and a folded one is a single row of covers, or its header alone.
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
    val isRearranging =
        isGridRearranging(
            gridSize = model.display.gridSize,
            sections =
                model.sections.joinToString { section ->
                    "${section.sectionId()} ${section.isCollapsed} ${section.entries.size}"
                },
        )
    val items =
        remember(model, actions, reorder, isRearranging, footer) {
            LibraryGridItems(
                model = model,
                actions = actions,
                reorder = reorder,
                isRearranging = isRearranging,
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

    val isReduced = LocalReduceMotion.current

    AnimatedContent(
        targetState = kind,
        transitionSpec = { tachiFadeThrough(isReduced) },
        label = "library layout",
    ) { currentKind ->
        items.Layout(kind = currentKind, scroller = scroller, contentPadding = contentPadding, modifier = gridModifier)
    }
}

// True from the composition that changes the columns, the categories or how many works they show until the grid has
// laid them out.
@Composable
private fun isGridRearranging(
    gridSize: Float,
    sections: String,
): Boolean {
    val arrangement = gridSize to sections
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

@Suppress("TooManyFunctions") // The three layouts draw the same headers and entries.
private class LibraryGridItems(
    private val model: LibraryGridModel,
    private val actions: LibraryGridActions,
    private val reorder: LibraryReorderState,
    // While the grid changes its columns, a category folds or a filter leaves works out, everything jumps to its place
    // at once, as J2K's list does: covers that slide would fly over each other, or under a header that does not slide
    // with them.
    private val isRearranging: Boolean,
    private val footer: (@Composable () -> Unit)?,
) {
    private val display = model.display
    private val onEvent = actions.onEvent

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

            if (model.isHeaderShown) {
                scope.item(key = headerKey(sectionId), contentType = HEADER_CONTENT_TYPE) { Header(section) }
            }

            if (model.isRow(section)) {
                scope.item(key = rowKey(sectionId), contentType = LibraryLayout.ROW) {
                    CoverRow(section = section, margin = TachiTokens.CardMargin)
                }
            } else if (!section.isCollapsed) {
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

        footer?.let { content -> scope.item(key = FOOTER_KEY) { content() } }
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

            if (model.isRow(section)) {
                scope.item(
                    key = rowKey(sectionId),
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = LibraryLayout.ROW,
                ) { CoverRow(section = section, margin = gridMargin()) }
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

        footer?.let { content ->
            scope.item(key = FOOTER_KEY, span = { GridItemSpan(maxLineSpan) }) { GridFooter(content) }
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

            if (model.isRow(section)) {
                scope.item(
                    key = rowKey(sectionId),
                    contentType = LibraryLayout.ROW,
                    span = StaggeredGridItemSpan.FullLine,
                ) { CoverRow(section = section, margin = gridMargin()) }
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
                    val placed =
                        Modifier.animateItem(
                            fadeInSpec = fadeIn(),
                            // A removed cover leaves at once: fading, it would lie under what takes its place.
                            fadeOutSpec = null,
                            placementSpec = placement(itemKey),
                        )

                    if (isList) {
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

        footer?.let { content ->
            scope.item(key = FOOTER_KEY, span = StaggeredGridItemSpan.FullLine) { GridFooter(content) }
        }
    }

    @Composable
    private fun Header(section: LibrarySection) {
        val title = librarySectionTitle(section.key, section.title)
        // A lone section has no refresh: the pull already updates it.
        val isUpdatable = !model.isScoped && section.key != LibraryGroupKey.All && model.sections.size > 1
        val onUpdate =
            { onEvent(LibraryEvent.SectionUpdateRequested(section = section.key, name = title)) }
                .takeIf { isUpdatable && !model.isSelecting }

        val switcher = model.switcher
        var opened by remember { mutableStateOf(LibraryHeaderMenu.NONE) }
        val close = { opened = LibraryHeaderMenu.NONE }
        val onFold = section.collapseEvent().takeUnless { model.isScoped }?.let { fold -> { onEvent(fold) } }

        LibrarySwipeHeader(onUpdate = onUpdate, onOtherSwipe = actions.onSwipeToNext) {
            LibrarySectionHeader(
                section = section,
                onToggleCollapse = { opened = LibraryHeaderMenu.CATEGORIES }.takeIf { switcher != null } ?: onFold,
                isPicker = switcher != null,
                onTitleLongClick =
                    { opened = LibraryHeaderMenu.SECTION }.takeUnless {
                        model.isScoped || model.isSelecting
                    },
                onSortClick = { opened = LibraryHeaderMenu.SORT },
                onSelectClick =
                    { onEvent(LibraryEvent.SectionSelectionToggled(section.key)) }
                        .takeIf { model.isSelecting && !section.isCollapsed && section.entries.isNotEmpty() },
                isSelected =
                    section.entries.isNotEmpty() && section.entries.all { entry -> entry.key in model.selectedKeys },
                onUpdateClick = onUpdate,
                isUpdating = section.isUpdatedBy(model.runningUpdate),
                modifier = Modifier.fillMaxWidth(),
                titleMenu = {
                    if (opened ==
                        LibraryHeaderMenu.SECTION
                    ) {
                        SectionMenu(section, onDismiss = close)
                    }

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
    private fun SectionMenu(
        section: LibrarySection,
        onDismiss: () -> Unit,
    ) {
        val sectionId = section.sectionId()

        LibrarySectionMenu(
            section = section,
            layout = display.layoutFor(sectionId),
            onLayoutPick = { layout ->
                onEvent(LibraryEvent.DisplaySettingsChanged(display.withLayout(layout = layout, sectionId = sectionId)))
            },
            onSelect =
                { onEvent(LibraryEvent.SectionSelectionToggled(section.key)) }
                    .takeIf { section.entries.isNotEmpty() },
            onEdit =
                (section.key as? LibraryGroupKey.Category)?.let { key ->
                    { actions.onCategoryEdit(key.category?.id) }
                },
            onDismiss = onDismiss,
        )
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
    ) {
        LibraryCoverRow(entries = section.entries, listMargin = margin, edge = gridMargin()) { entry, modifier ->
            GridEntry(
                entry = entry,
                itemKey = libraryEntryKey(sectionId = section.sectionId(), key = entry.key),
                layout = LibraryLayout.ROW,
                modifier = modifier,
            )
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
        val menu = remember { mutableStateOf(false) }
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
                    items.longClick(entry.key, menu)
                },
                isOutlined = display.isOutlineOnCovers,
                isSourceBadgeShown = display.isSourceBadgeShown,
                isSelected = entry.key in model.selectedKeys,
                modifier = Modifier.background(tachiCardColor()),
            )

            if (menu.value) EntryMenu(entry = entry, itemKey = itemKey, onDismiss = { menu.value = false })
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
        val menu = remember { mutableStateOf(false) }

        Box(modifier = modifier) {
            LibraryGridItem(
                entry = entry,
                layout = layout,
                onClick = { items.click(entry.key) },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    items.longClick(entry.key, menu)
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

            if (menu.value) EntryMenu(entry = entry, itemKey = itemKey, onDismiss = { menu.value = false })
        }
    }

    // The menu a long press opens. When the same press goes on to drag the entry, the menu leaves.
    @Composable
    private fun EntryMenu(
        entry: LibraryEntryItem,
        itemKey: String,
        onDismiss: () -> Unit,
    ) {
        val latestOnDismiss by rememberUpdatedState(onDismiss)

        LibraryWorkMenu(entry = entry, actions = actions, onDismiss = onDismiss)
        LaunchedEffect(reorder, itemKey) {
            snapshotFlow { reorder.translation(itemKey).getDistance() }.first { distance -> distance > 0f }
            latestOnDismiss()
        }
    }

    // While entries are picked a tap picks or drops one instead of opening it.
    private fun click(key: WorkKey) {
        if (model.isSelecting) onEvent(LibraryEvent.EntrySelectionToggled(key)) else actions.onEntryClick(key)
    }

    // While selecting, a long press picks the range up to the entry, as in J2K.
    private fun longClick(
        key: WorkKey,
        menu: MutableState<Boolean>,
    ) {
        if (model.isSelecting) onEvent(LibraryEvent.EntryRangeSelected(key)) else menu.value = true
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
private fun GridFooter(content: @Composable () -> Unit) {
    Box(modifier = Modifier.padding(horizontal = TachiTokens.CardMargin - gridMargin())) { content() }
}
