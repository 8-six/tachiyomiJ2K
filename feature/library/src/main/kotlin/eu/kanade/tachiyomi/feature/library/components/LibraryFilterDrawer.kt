@file:Suppress("TooManyFunctions") // The drawer, its stages, its swipe and its sizing helpers.

package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.designsystem.theme.tachiSheetSlideSpec
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.fadesAtEdges
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.UnreadFilter
import eu.kanade.tachiyomi.feature.library.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.max

const val LIBRARY_FILTER_DRAWER_TAG = "library_filter_drawer"

private val DrawerEdge = 16.dp
private val ChipGap = 8.dp
private val HandleWidth = 36.dp
private val HandleHeight = 4.dp

// A tap also counts in the 48 dp round it.
private val HandleRoom = 32.dp
private val ChipsTop = 4.dp
private val ChipsBottom = 12.dp
private val ShadowRoom = 12.dp
private val FullSheetTopMargin = 72.dp
private const val DRAG_VELOCITY_THRESHOLD = 400f

/**
 * Where the J2K filter drawer rests: gone, a single row of filter chips, the chips and the actions, or the
 * chips with the display options open in the same drawer.
 */
internal enum class LibraryDrawerStage {
    HIDDEN,
    PEEK,
    EXPANDED,
    OPTIONS,
    ;

    /** What tapping the current page's icon in the navigation bar does: peek, then expand, then close. */
    fun next(): LibraryDrawerStage =
        when (this) {
            HIDDEN -> PEEK
            PEEK -> EXPANDED
            EXPANDED, OPTIONS -> HIDDEN
        }

    fun swipedUp(): LibraryDrawerStage =
        if (this == HIDDEN) {
            HIDDEN
        } else if (this == PEEK) {
            EXPANDED
        } else {
            this
        }

    fun swipedDown(): LibraryDrawerStage =
        when (this) {
            OPTIONS -> EXPANDED
            EXPANDED -> PEEK
            PEEK, HIDDEN -> HIDDEN
        }

    /** What the toolbar's filter button does: peek, expand, open the display options, then close. */
    fun filterButton(): LibraryDrawerStage = if (this == EXPANDED) OPTIONS else next()

    /** What a tap on the filter row does: open the drawer fully, or fall back to the peek. */
    fun toggledFilterRow(): LibraryDrawerStage = if (this == PEEK) EXPANDED else PEEK
}

/**
 * The J2K library drawer that sits above the navigation bar. It peeks as one row of filter chips and
 * expands to the group, fold and display actions. A tap on the current page's navigation icon steps
 * through its stages, and a swipe on it moves up or down.
 */
@Suppress("LongParameterList") // Stage, filter state, their callbacks and the modifier are separate inputs.
@Composable
internal fun LibraryFilterDrawer(
    stage: LibraryDrawerStage,
    state: LibraryFilterSheetState,
    onFilterChange: (LibraryFilter) -> Unit,
    actions: LibraryFilterSheetActions,
    onStageChange: (LibraryDrawerStage) -> Unit,
    modifier: Modifier = Modifier,
    onHeightChange: (Int) -> Unit = {},
    back: LibraryDrawerBackState = remember { LibraryDrawerBackState() },
    options: @Composable () -> Unit = {},
) {
    val isReduced = LocalReduceMotion.current
    val isHidden = stage == LibraryDrawerStage.HIDDEN
    // The drawer stays composed and only slides, so its first open does not wait for a composition. Its content is
    // left out while the page arrives, a time when every frame counts.
    val isComposed = rememberPageArrived() || !isHidden
    val hiddenState =
        animateFloatAsState(
            targetValue = if (isHidden) 1f else 0f,
            animationSpec = tachiSheetSlideSpec(isEntering = !isHidden, isReduced = isReduced || back.isReplaced),
            label = "drawer slide",
        )
    // J2K moves the filters in use to the front while the drawer is away, never under a finger.
    val opening = remember { mutableIntStateOf(0) }
    val order =
        remember(opening.intValue, state.filterOrder) {
            state.filterOrder.sortedByDescending { item -> state.isFiltering(item) }
        }

    // The content keeps the last stage shown while the drawer leaves.
    var shown by remember { mutableStateOf(LibraryDrawerStage.PEEK) }

    if (!isHidden) shown = stage

    SideEffect { back.onStageShown(stage) }

    // Once the drawer is away, the options are disposed so they take no part in the list's updates.
    LaunchedEffect(isHidden) {
        if (isHidden) {
            snapshotFlow { hiddenState.value }.first { fraction -> fraction >= 1f }
            shown = LibraryDrawerStage.PEEK
            opening.intValue++
            back.clear()
        }
    }

    DisposableEffect(onHeightChange) { onDispose { onHeightChange(0) } }

    Box(
        modifier = modifier.fillMaxWidth().clipToBounds(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        DrawerSurface(
            stage = shown,
            hiddenFraction = { hiddenState.value },
            isOpen = !isHidden,
            onStageChange = onStageChange,
            onHeightChange = onHeightChange,
            back = back,
        ) {
            if (isComposed) {
                DrawerContent(
                    stage = shown,
                    state = state.copy(filterOrder = order),
                    onFilterChange = onFilterChange,
                    actions = actions,
                    onStageChange = onStageChange,
                    options = options,
                )
            }
        }
    }
}

@Composable
private fun rememberPageArrived(): Boolean {
    var hasArrived by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(ARRIVAL_MILLIS)
        hasArrived = true
    }

    return hasArrived
}

// The room of the drawer's shadow is fixed; the stage, the slide, the callbacks and the content are separate.
@Suppress("ktlint:tachi:fixed-gap", "LongParameterList")
@Composable
private fun DrawerSurface(
    stage: LibraryDrawerStage,
    hiddenFraction: () -> Float,
    isOpen: Boolean,
    onStageChange: (LibraryDrawerStage) -> Unit,
    onHeightChange: (Int) -> Unit,
    back: LibraryDrawerBackState,
    content: @Composable () -> Unit,
) {
    var height by remember { mutableIntStateOf(0) }
    val flingSwipe = rememberDrawerFlingSwipe(stage = stage, onStageChange = onStageChange)

    val isDrawerOpen by rememberUpdatedState(isOpen)

    // Told as it grows, not as it is composed: what stands on the drawer goes up with it.
    LaunchedEffect(onHeightChange) {
        snapshotFlow { if (isDrawerOpen) height else 0 }.collect { shown -> onHeightChange(shown) }
    }

    // A drawer that is away is out of the focus order and of the screen reader's.
    val presence =
        if (isOpen) {
            Modifier.testTag(LIBRARY_FILTER_DRAWER_TAG)
        } else {
            Modifier.clearAndSetSemantics {}.focusProperties { canFocus = false }
        }

    val measured =
        Modifier.onSizeChanged { size ->
            height = size.height
            back.onMeasured(stage = stage, height = size.height)
        }

    // Down by the slide that hides the drawer or by the back gesture, whichever took it further.
    val slide =
        Modifier.graphicsLayer {
            val hiddenTravel = size.height + ShadowRoom.toPx()
            val dragged = back.offset(height = size.height.toInt(), hiddenTravel = hiddenTravel)

            translationY = max(a = hiddenTravel * hiddenFraction(), b = dragged)
        }

    val shape = drawerShape(MaterialTheme.shapes)

    Surface(
        modifier =
            Modifier
                .padding(top = ShadowRoom)
                .widthIn(max = LibrarySurfaceMaxWidth)
                .fillMaxWidth()
                .then(measured)
                .then(slide)
                .then(presence)
                .drawerSwipe(stage = stage, onStageChange = onStageChange)
                .nestedScroll(flingSwipe),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
    ) {
        content()
    }
}

/** The drawer keeps its top corners from the theme and sits square against the navigation bar. */
internal fun drawerShape(shapes: Shapes): CornerBasedShape =
    shapes.extraLarge.copy(
        bottomEnd = CornerSize(0.dp),
        bottomStart = CornerSize(0.dp),
    )

@Suppress("LongParameterList") // The stage, the filter state, its callbacks and the options slot.
@Composable
private fun DrawerContent(
    stage: LibraryDrawerStage,
    state: LibraryFilterSheetState,
    onFilterChange: (LibraryFilter) -> Unit,
    actions: LibraryFilterSheetActions,
    onStageChange: (LibraryDrawerStage) -> Unit,
    options: @Composable () -> Unit,
) {
    // M3 keeps a sheet at no more than half the screen at rest and leaves 72 dp above it when it is full.
    val maxHeight by animateDpAsState(
        targetValue =
            if (stage ==
                LibraryDrawerStage.OPTIONS
            ) {
                rememberDrawerFullHeight()
            } else {
                rememberDrawerMaxHeight()
            },
        animationSpec = if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "drawer height",
    )

    val scroll = rememberScrollState()
    // A drawer whose content fits leaves the drag to the drawer, so it moves the drawer and never reaches the library
    // behind it; the full drawer and one that overflows scroll.
    val isScrollable = stage == LibraryDrawerStage.OPTIONS || scroll.maxValue > 0
    val sizeSpec = if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.fastSpatialSpec<IntSize>()
    val scrolling = Modifier.heightIn(max = maxHeight).verticalScroll(state = scroll, enabled = isScrollable)

    Column(modifier = scrolling.animateContentSize(sizeSpec)) {
        DrawerHandle(onClick = { onStageChange(stage.next()) })

        FilterRow(
            state = state,
            isExpanded = stage != LibraryDrawerStage.PEEK,
            // Open, every filter shows at once, as J2K's full filter sheet does.
            isWrapped = stage == LibraryDrawerStage.EXPANDED,
            onFilterChange = onFilterChange,
            onToggle = { onStageChange(stage.toggledFilterRow()) },
        )

        when (stage) {
            LibraryDrawerStage.EXPANDED -> {
                DrawerActions(
                    state = state,
                    onFilterChange = onFilterChange,
                    actions = actions,
                )
                DrawerTrackers(state = state, onFilterChange = onFilterChange)
            }

            LibraryDrawerStage.OPTIONS -> {
                options()
            }

            LibraryDrawerStage.PEEK, LibraryDrawerStage.HIDDEN -> {
                // Only the chips show.
            }
        }
    }
}

@Composable
private fun DrawerHandle(onClick: () -> Unit) {
    val label = stringResource(R.string.library_filter_handle)

    Box(
        modifier =
            Modifier
                .semantics { contentDescription = label }
                .fillMaxWidth()
                .height(HandleRoom)
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            // The handle stays a pill in every corner style.
            modifier =
                Modifier
                    .size(width = HandleWidth, height = HandleHeight)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = HANDLE_ALPHA), CircleShape),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterRow(
    state: LibraryFilterSheetState,
    isExpanded: Boolean,
    isWrapped: Boolean,
    onFilterChange: (LibraryFilter) -> Unit,
    onToggle: () -> Unit,
) {
    val padding =
        Modifier
            .fillMaxWidth()
            .padding(horizontal = scaled(DrawerEdge))
            .padding(top = scaled(ChipsTop), bottom = scaled(ChipsBottom))
    val chips = @Composable {
        FilterToggle(state = state, isExpanded = isExpanded, onFilterChange = onFilterChange, onToggle = onToggle)
        FilterChips(state = state, onFilterChange = onFilterChange)
    }

    if (isWrapped) {
        FlowRow(
            modifier = padding,
            horizontalArrangement = Arrangement.spacedBy(scaled(ChipGap)),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            chips()
        }
    } else {
        val scroll = rememberScrollState()

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fadesAtEdges(scroll)
                    .horizontalScroll(scroll)
                    .then(padding),
            horizontalArrangement = Arrangement.spacedBy(scaled(ChipGap)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            chips()
        }
    }
}

@Composable
private fun FilterToggle(
    state: LibraryFilterSheetState,
    isExpanded: Boolean,
    onFilterChange: (LibraryFilter) -> Unit,
    onToggle: () -> Unit,
) {
    val label = stringResource(R.string.library_filter)
    val clearLabel = stringResource(R.string.library_clear_filters)
    val isActive = state.filter.isActive
    val clearFilter = { onFilterChange(LibraryFilter()) }
    val buttonColor = if (isExpanded) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent

    Box(
        // The round filter button is deliberate in every corner style.
        modifier =
            Modifier
                .size(TachiTokens.TouchTarget)
                .clip(CircleShape)
                .background(color = buttonColor, shape = CircleShape)
                .combinedClickable(
                    onClick = onToggle,
                    onLongClick = clearFilter.takeIf { isActive },
                    onLongClickLabel = clearLabel.takeIf { isActive },
                    role = Role.Button,
                    onClickLabel = label,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_filter_list_24dp),
            contentDescription = label,
            modifier = Modifier.size(TachiTokens.Icon),
        )
    }
}

@Composable
private fun FilterChips(
    state: LibraryFilterSheetState,
    onFilterChange: (LibraryFilter) -> Unit,
) {
    state.shownItems.forEach { item ->
        val group = item.group

        if (group == null) {
            DrawerSeriesTypes(seriesTypes = state.seriesTypes, filter = state.filter, onFilterChange = onFilterChange)
        } else {
            LibraryFilterChoice(
                labels = group.labels(),
                choice = group.choiceIn(state.filter),
                onChoice = { choice -> onFilterChange(group.pick(state.filter, choice)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DrawerActions(
    state: LibraryFilterSheetState,
    onFilterChange: (LibraryFilter) -> Unit,
    actions: LibraryFilterSheetActions,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = scaled(DrawerEdge)).padding(bottom = scaled(ChipGap)),
        horizontalArrangement = Arrangement.spacedBy(scaled(ChipGap)),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        DrawerAction(
            icon = painterResource(R.drawable.ic_label_outline_24dp),
            label = stringResource(R.string.library_group_by),
            onClick = actions.onGroupByClick,
        )

        state.areAllExpanded?.let { areAllExpanded ->
            DrawerAction(
                icon =
                    rememberVectorPainter(
                        if (areAllExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    ),
                label =
                    stringResource(
                        if (areAllExpanded) R.string.library_collapse_all else R.string.library_expand_all,
                    ),
                onClick = { actions.onExpandAll(!areAllExpanded) },
            )
        }

        DrawerAction(
            icon = painterResource(R.drawable.ic_drag_handle_24dp),
            label = stringResource(R.string.library_reorder_filters),
            onClick = actions.onReorderFiltersClick,
        )

        DrawerAction(
            icon = painterResource(R.drawable.ic_tune_24dp),
            label = stringResource(R.string.library_display_options),
            onClick = actions.onDisplayOptionsClick,
        )

        if (state.filter.isActive) {
            TachiTextButton(onClick = { onFilterChange(LibraryFilter()) }) {
                Text(stringResource(R.string.library_clear_filters))
            }
        }
    }
}

@Composable
private fun DrawerAction(
    icon: Painter,
    label: String,
    onClick: () -> Unit,
) {
    TachiTextButton(
        onClick = onClick,
        colors =
            ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
    ) {
        Icon(painter = icon, contentDescription = null, modifier = Modifier.padding(end = scaled(ChipGap)).size(20.dp))
        Text(label)
    }
}

private const val HANDLE_ALPHA = 0.4f
private const val ARRIVAL_MILLIS = 600L

@Preview
@Composable
private fun LibraryFilterDrawerPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryFilterDrawer(
            stage = LibraryDrawerStage.EXPANDED,
            state =
                LibraryFilterSheetState(
                    filter = LibraryFilter(unread = UnreadFilter.INCLUDE, downloaded = FilterState.EXCLUDE),
                    areAllExpanded = true,
                ),
            onFilterChange = {},
            actions = LibraryFilterSheetActions(),
            onStageChange = {},
        )
    }
}

// M3 keeps a sheet at no more than half the screen at rest; the content scrolls inside it.
@ReadOnlyComposable
@Composable
private fun rememberDrawerMaxHeight(): Dp =
    with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height
            .toDp()
    } / 2

// A full drawer leaves M3's 72 dp margin above it, as a modal sheet does.
@ReadOnlyComposable
@Composable
private fun rememberDrawerFullHeight(): Dp =
    with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height
            .toDp()
    } - FullSheetTopMargin

private fun Modifier.drawerSwipe(
    stage: LibraryDrawerStage,
    onStageChange: (LibraryDrawerStage) -> Unit,
): Modifier =
    draggable(
        orientation = Orientation.Vertical,
        state = DrawerDragState,
        onDragStopped = { velocity ->
            when {
                velocity < -DRAG_VELOCITY_THRESHOLD -> onStageChange(stage.swipedUp())
                velocity > DRAG_VELOCITY_THRESHOLD -> onStageChange(stage.swipedDown())
            }
        },
    )

private val DrawerDragState = DraggableState {}

// The drawer's content scrolls, so it takes the drag first; a fling it cannot use moves the drawer instead.
@Composable
private fun rememberDrawerFlingSwipe(
    stage: LibraryDrawerStage,
    onStageChange: (LibraryDrawerStage) -> Unit,
): NestedScrollConnection {
    val currentStage by rememberUpdatedState(stage)
    val currentOnStageChange by rememberUpdatedState(onStageChange)

    return remember {
        object : NestedScrollConnection {
            // The drawer keeps the drag its content leaves, so the library's pull to refresh never sees it.
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset = available

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity {
                when {
                    available.y < -DRAG_VELOCITY_THRESHOLD -> currentOnStageChange(currentStage.swipedUp())
                    available.y > DRAG_VELOCITY_THRESHOLD -> currentOnStageChange(currentStage.swipedDown())
                }

                return available
            }
        }
    }
}
