package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.feature.library.components.LibraryCategorySheet
import eu.kanade.tachiyomi.feature.library.components.LibraryRemoveDialog
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.categoryPicks

/** The categories or the removal of the one work in [target]. */
@Composable
internal fun LibraryWorkHost(
    target: LibraryWorkTarget,
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
) {
    val keys = setOf(target.key ?: return)

    when (target.sheet) {
        LibraryWorkSheet.CATEGORIES -> {
            LibraryCategorySheet(
                picks = { state.categoryPicks(keys) },
                onEvent = onEvent,
                onDismiss = target::close,
                keys = keys,
            )
        }

        LibraryWorkSheet.REMOVE -> {
            LibraryRemoveDialog(
                count = 1,
                onConfirm = { isFromLibrary ->
                    target.close()
                    onEvent(LibraryEvent.SelectionRemoved(isFromLibrary = isFromLibrary, keys = keys))
                },
                onDismiss = target::close,
            )
        }
    }
}
