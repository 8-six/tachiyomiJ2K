package eu.kanade.tachiyomi.feature.library.screens

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.feature.library.components.LibraryDrawerStage
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterDrawer
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterSheetActions
import eu.kanade.tachiyomi.feature.library.components.filterSheetState
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import kotlinx.coroutines.flow.Flow

// Tapping the current page's icon in the navigation bar steps the drawer, as in J2K; back closes it.
@Composable
internal fun rememberLibraryDrawerStage(
    reselectEvents: Flow<Unit>,
    onDisplayOptions: () -> Unit,
): MutableState<LibraryDrawerStage> {
    val stage = rememberSaveable { mutableStateOf(LibraryDrawerStage.HIDDEN) }
    val currentOnDisplayOptions by rememberUpdatedState(onDisplayOptions)

    LaunchedEffect(reselectEvents) {
        reselectEvents.collect {
            // The second tap goes straight to the display options, where the grouping lives too.
            if (stage.value == LibraryDrawerStage.PEEK) {
                stage.value = LibraryDrawerStage.HIDDEN
                currentOnDisplayOptions()
            } else {
                stage.value = stage.value.next()
            }
        }
    }

    BackHandler(enabled = stage.value != LibraryDrawerStage.HIDDEN) { stage.value = LibraryDrawerStage.HIDDEN }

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
) {
    // One sheet at a time: a sheet takes the drawer's place, as in J2K.
    val openSheet = { sheet: LibrarySheet ->
        onStageChange(LibraryDrawerStage.HIDDEN)
        onSheetChange(sheet)
    }

    LibraryFilterDrawer(
        stage = stage,
        state = state.filterSheetState(),
        onFilterChange = { filter -> onEvent(LibraryEvent.FilterChanged(filter)) },
        actions =
            LibraryFilterSheetActions(
                onExpandAll = { expand -> onEvent(LibraryEvent.AllSectionsCollapsedChanged(isCollapsed = !expand)) },
                onGroupByClick = { openSheet(LibrarySheet.GROUPING) },
                onDisplayOptionsClick = { openSheet(LibrarySheet.DISPLAY) },
            ),
        onStageChange = onStageChange,
        modifier = modifier,
    )
}
