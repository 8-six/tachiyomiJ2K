package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.feature.library.categories.CategoriesEditor
import eu.kanade.tachiyomi.feature.library.components.LibraryPanel
import eu.kanade.tachiyomi.feature.library.components.LibraryPanelPage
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
    editor: CategoriesEditor,
    onEvent: (LibraryEvent) -> Unit,
    onDismiss: () -> Unit,
    onSearchInsert: (LibrarySearchInsert) -> Unit = {},
    gridWidthPx: Int = 0,
) {
    when (sheet) {
        LibrarySheet.NONE -> {
            // No sheet is open.
        }

        LibrarySheet.PANEL, LibrarySheet.CATEGORIES -> {
            LibraryPanel(
                state = state,
                // Only the panel that opened to edit a category goes to it.
                editor = if (sheet == LibrarySheet.CATEGORIES) editor else editor.copy(editedId = null),
                gridWidthPx = gridWidthPx,
                onEvent = onEvent,
                onDismiss = onDismiss,
                initialPage =
                    if (sheet == LibrarySheet.CATEGORIES) LibraryPanelPage.CATEGORIES else LibraryPanelPage.DISPLAY,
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
