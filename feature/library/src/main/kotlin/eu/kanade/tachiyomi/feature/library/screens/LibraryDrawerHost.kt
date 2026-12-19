package eu.kanade.tachiyomi.feature.library.screens

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.feature.library.components.LibraryDisplaySheetContent
import eu.kanade.tachiyomi.feature.library.components.LibraryDrawerStage
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterDrawer
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterSheetActions
import eu.kanade.tachiyomi.feature.library.components.displaySheetState
import eu.kanade.tachiyomi.feature.library.components.filterSheetState
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import kotlinx.coroutines.flow.Flow

// Tapping the current page's icon in the navigation bar steps the drawer, as in J2K; back steps it down.
@Composable
internal fun rememberLibraryDrawerStage(reselectEvents: Flow<Unit>): MutableState<LibraryDrawerStage> {
    val stage = rememberSaveable { mutableStateOf(LibraryDrawerStage.HIDDEN) }

    LaunchedEffect(reselectEvents) { reselectEvents.collect { stage.value = stage.value.next() } }
    // Back steps the expanded drawer down to its chips first, as J2K does, then closes it.
    BackHandler(enabled = stage.value != LibraryDrawerStage.HIDDEN) {
        stage.value =
            stage.value.swipedDown()
    }

    return stage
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
) {
    // The grouping sheet takes the drawer's place, as in J2K; the display options open inside the drawer.
    val openGrouping = {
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
            ),
        onStageChange = onStageChange,
        modifier = modifier,
        onHeightChange = onHeightChange,
        options = {
            LibraryDisplaySheetContent(
                state = state.displaySheetState(),
                onDisplayChange = { display -> onEvent(LibraryEvent.DisplaySettingsChanged(display)) },
                onBadgesChange = { badges -> onEvent(LibraryEvent.BadgeSettingsChanged(badges)) },
                // The drawer scrolls its whole content, so the options do not scroll on their own.
                isScrollable = false,
                onEditCategories = {
                    onStageChange(LibraryDrawerStage.HIDDEN)
                    onEvent(LibraryEvent.EditCategoriesClicked)
                },
            )
        },
    )
}
