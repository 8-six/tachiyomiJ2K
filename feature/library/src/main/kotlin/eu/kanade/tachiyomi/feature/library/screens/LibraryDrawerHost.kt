package eu.kanade.tachiyomi.feature.library.screens

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.feature.library.components.LibraryDrawerBackState
import eu.kanade.tachiyomi.feature.library.components.LibraryDrawerStage
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterDrawer
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterOrderDialog
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterSheetActions
import eu.kanade.tachiyomi.feature.library.components.filterSheetState
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import kotlinx.coroutines.flow.Flow

// Tapping the current page's icon in the navigation bar steps the drawer, as in J2K; back steps it down.
@Composable
internal fun rememberLibraryDrawerStage(
    reselectEvents: Flow<Unit>,
    back: LibraryDrawerBackState,
): MutableState<LibraryDrawerStage> {
    val stage = rememberSaveable { mutableStateOf(LibraryDrawerStage.HIDDEN) }

    LaunchedEffect(reselectEvents) { reselectEvents.collect { stage.value = stage.value.next() } }
    LibraryDrawerBackHandler(stage = stage.value, back = back, onStageChange = { next -> stage.value = next })

    return stage
}

// Back steps the expanded drawer down to its chips first, as J2K does, then closes it. With the gesture the drawer
// follows the finger, except with motion reduced.
@Composable
private fun LibraryDrawerBackHandler(
    stage: LibraryDrawerStage,
    back: LibraryDrawerBackState,
    onStageChange: (LibraryDrawerStage) -> Unit,
) {
    val isReduced = LocalReduceMotion.current

    PredictiveBackHandler(enabled = stage != LibraryDrawerStage.HIDDEN) { gesture ->
        val from = stage
        var isCommitted = false

        try {
            gesture.collect { event -> if (!isReduced) back.follow(stage = from, fraction = event.progress) }
            isCommitted = true
            onStageChange(from.swipedDown())
        } finally {
            if (!isCommitted) back.clear()
        }
    }
}

@Suppress("LongParameterList") // Stage, state, events, the two callbacks and the modifier are separate inputs.
@Composable
internal fun LibraryFilterDrawerHost(
    stage: LibraryDrawerStage,
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    onStageChange: (LibraryDrawerStage) -> Unit,
    onSheetChange: (LibrarySheet) -> Unit,
    modifier: Modifier = Modifier,
    onHeightChange: (Int) -> Unit = {},
    back: LibraryDrawerBackState = remember { LibraryDrawerBackState() },
) {
    var isReorderingFilters by rememberSaveable { mutableStateOf(false) }

    // The grouping sheet takes the drawer's place, as in J2K; the display options take it too.
    val openGrouping = {
        back.isReplaced = true
        onStageChange(LibraryDrawerStage.HIDDEN)
        onSheetChange(LibrarySheet.GROUPING)
    }

    LibraryFilterDrawer(
        stage = stage,
        state = state.filterSheetState(),
        onFilterChange = { filter -> onEvent(LibraryEvent.FilterChanged(filter)) },
        actions =
            LibraryFilterSheetActions(
                onExpandAll = { expand -> onEvent(LibraryEvent.AllSectionsCollapsedChanged(isCollapsed = !expand)) },
                onGroupByClick = openGrouping,
                onDisplayOptionsClick = { onStageChange(LibraryDrawerStage.OPTIONS) },
                onReorderFiltersClick = { isReorderingFilters = true },
            ),
        onStageChange = onStageChange,
        modifier = modifier,
        onHeightChange = onHeightChange,
        back = back,
        options = {},
    )

    if (isReorderingFilters) {
        LibraryFilterOrderDialog(
            order = state.filterOrder,
            onConfirm = { order ->
                isReorderingFilters = false
                onEvent(LibraryEvent.FilterOrderChanged(order))
            },
            onDismiss = { isReorderingFilters = false },
        )
    }
}
