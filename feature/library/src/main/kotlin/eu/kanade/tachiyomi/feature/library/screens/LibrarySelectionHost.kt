package eu.kanade.tachiyomi.feature.library.screens

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import eu.kanade.tachiyomi.core.ui.components.ShareTextEffect
import eu.kanade.tachiyomi.feature.library.components.LibraryBulkEditDialog
import eu.kanade.tachiyomi.feature.library.components.selectedCovers
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState

// Back ends the selection before it leaves the page. "Edit" and "Share" open over the library.
@Composable
internal fun LibrarySelectionHost(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
) {
    // Added as the selection starts, so it comes before what the page had open.
    if (state.isSelecting) BackHandler { onEvent(LibraryEvent.SelectionCleared) }

    state.bulkEdit?.let { form ->
        LibraryBulkEditDialog(form = form, covers = state.selectedCovers(), onEvent = onEvent)
    }

    // The addresses, one a line.
    ShareTextEffect(text = state.shareText, onDone = { onEvent(LibraryEvent.ShareHandled) })
}
