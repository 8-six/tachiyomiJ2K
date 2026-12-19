package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.tachiSheetEnter
import eu.kanade.tachiyomi.core.designsystem.theme.tachiSheetExit
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.UnreadFilter
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryFilterGroup

const val LIBRARY_FILTER_DRAWER_TAG = "library_filter_drawer"

private val DrawerCorner = 28.dp
private val DrawerEdge = 16.dp
private val ChipGap = 8.dp
private val HandleWidth = 36.dp
private val HandleHeight = 4.dp
private val HandleTouchHeight = 20.dp
private const val DRAG_VELOCITY_THRESHOLD = 400f

/** Where the J2K filter drawer rests: gone, a single row of filter chips, or the chips and the actions. */
internal enum class LibraryDrawerStage {
    HIDDEN,
    PEEK,
    EXPANDED,
    ;

    /** What tapping the current page's icon in the navigation bar does: peek, then expand, then close. */
    fun next(): LibraryDrawerStage =
        when (this) {
            HIDDEN -> PEEK
            PEEK -> EXPANDED
            EXPANDED -> HIDDEN
        }

    fun swipedUp(): LibraryDrawerStage = if (this == HIDDEN) HIDDEN else EXPANDED

    fun swipedDown(): LibraryDrawerStage = if (this == EXPANDED) PEEK else HIDDEN

    /** What a tap on the filter row does: open the drawer fully, or fall back to the peek. */
    fun toggledFilterRow(): LibraryDrawerStage = if (this == EXPANDED) PEEK else EXPANDED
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
) {
    // M3 keeps a sheet at no more than half the screen at rest; the content scrolls inside it.
    val maxHeight = rememberDrawerMaxHeight()

    val isReduced = LocalReduceMotion.current

    AnimatedVisibility(
        visible = stage != LibraryDrawerStage.HIDDEN,
        modifier = modifier,
        enter = tachiSheetEnter(isReduced),
        exit = tachiSheetExit(isReduced),
    ) {
        // The snackbar rides above the drawer, so it never covers the drawer's actions.
        DisposableEffect(onHeightChange) { onDispose { onHeightChange(0) } }

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            Surface(
                modifier =
                    Modifier
                        .widthIn(max = LibrarySurfaceMaxWidth)
                        .fillMaxWidth()
                        .testTag(LIBRARY_FILTER_DRAWER_TAG)
                        .onSizeChanged { size -> onHeightChange(size.height) }
                        .drawerSwipe(stage = stage, onStageChange = onStageChange),
                shape = RoundedCornerShape(topStart = DrawerCorner, topEnd = DrawerCorner),
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 3.dp,
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier =
                        Modifier
                            .heightIn(max = maxHeight)
                            .verticalScroll(rememberScrollState())
                            .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
                ) {
                    DrawerHandle(onClick = { onStageChange(stage.next()) })

                    FilterRow(
                        state = state,
                        isExpanded = stage == LibraryDrawerStage.EXPANDED,
                        onFilterChange = onFilterChange,
                        onToggle = { onStageChange(stage.toggledFilterRow()) },
                    )

                    if (stage == LibraryDrawerStage.EXPANDED) {
                        DrawerActions(state = state, onFilterChange = onFilterChange, actions = actions)
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerHandle(onClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().height(HandleTouchHeight).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(width = HandleWidth, height = HandleHeight)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = HANDLE_ALPHA), CircleShape),
        )
    }
}

@Composable
private fun FilterRow(
    state: LibraryFilterSheetState,
    isExpanded: Boolean,
    onFilterChange: (LibraryFilter) -> Unit,
    onToggle: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = DrawerEdge, vertical = ChipGap),
        horizontalArrangement = Arrangement.spacedBy(ChipGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onToggle,
            colors =
                IconButtonDefaults.iconButtonColors(
                    containerColor =
                        if (isExpanded) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_filter_list_24dp),
                contentDescription = stringResource(R.string.library_filter),
            )
        }

        LibraryFilterGroup.entries.forEach { group ->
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = DrawerEdge).padding(bottom = ChipGap),
        horizontalArrangement = Arrangement.spacedBy(ChipGap),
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
            icon = painterResource(R.drawable.ic_tune_24dp),
            label = stringResource(R.string.library_display_options),
            onClick = actions.onDisplayOptionsClick,
        )

        if (state.filter.isActive) {
            TextButton(onClick = { onFilterChange(LibraryFilter()) }) {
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
    TextButton(
        onClick = onClick,
        colors =
            ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
    ) {
        Icon(painter = icon, contentDescription = null, modifier = Modifier.padding(end = ChipGap).size(20.dp))
        Text(label)
    }
}

private const val HANDLE_ALPHA = 0.4f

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
