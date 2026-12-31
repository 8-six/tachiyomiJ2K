package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.feature.library.components.LibraryPanel
import eu.kanade.tachiyomi.feature.library.components.LibrarySearchBuilderSheet
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibrarySearchInsert
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.searchBuilderState

@Suppress("LongParameterList") // The sheet to show, its state, its callbacks and the grid's width.
@Composable
internal fun LibrarySheetHost(
    sheet: LibrarySheet,
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    onDismiss: () -> Unit,
    onSearchInsert: (LibrarySearchInsert) -> Unit = {},
    gridWidthPx: Int = 0,
) {
    when (sheet) {
        LibrarySheet.NONE -> {
            // No sheet is open.
        }

        LibrarySheet.PANEL -> {
            LibraryPanel(
                state = state,
                gridWidthPx = gridWidthPx,
                onEvent = { event ->
                    // The categories open over the library, so the sheet does not wait behind them.
                    if (event == LibraryEvent.EditCategoriesClicked) onDismiss()

                    onEvent(event)
                },
                onDismiss = onDismiss,
            )
        }

        LibrarySheet.SEARCH_BUILDER -> {
            LibrarySearchBuilderSheet(
                state = state.searchBuilderState(),
                onInsert = { insert ->
                    onDismiss()
                    onSearchInsert(insert)
                },
                onDismiss = onDismiss,
            )
        }
    }
}
