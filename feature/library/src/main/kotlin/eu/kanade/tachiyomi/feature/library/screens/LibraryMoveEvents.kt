package eu.kanade.tachiyomi.feature.library.screens

import android.content.res.Resources
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryNotice
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.undone
import kotlinx.coroutines.launch

/** The library's snackbar, and the grid's events with the J2K "Moved to" note after a move. */
@Stable
internal data class LibraryMoveEvents(
    val host: SnackbarHostState,
    val onEvent: (LibraryEvent) -> Unit,
)

/**
 * Sends the grid's events on, and after a drag into another category shows the J2K "Moved to"
 * snackbar whose Undo puts the entry back where it was.
 */
@Composable
internal fun rememberLibraryMoveEvents(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
): LibraryMoveEvents {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val currentState by rememberUpdatedState(state)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val host = remember { SnackbarHostState() }

    state.notice?.let { notice -> LibraryNoticeEffect(notice = notice, host = host, onEvent = onEvent) }

    return remember(resources, scope, host) {
        LibraryMoveEvents(host = host) { event ->
            currentOnEvent(event)

            if (event is LibraryEvent.EntryMovedToCategory) {
                val categories = currentState.currentCategories
                val name = categories.firstOrNull { tab -> tab.id == event.toCategoryId }?.name.orEmpty()

                scope.launch {
                    host.currentSnackbarData?.dismiss()

                    val result =
                        host.showSnackbar(
                            message = resources.getString(R.string.library_moved_to, name),
                            actionLabel = resources.getString(R.string.library_undo),
                            duration = SnackbarDuration.Long,
                        )

                    if (result == SnackbarResult.ActionPerformed) currentOnEvent(event.undone())
                }
            }
        }
    }
}

// The snackbar after a bulk action; Undo sends the notice back, and so does letting it go.
@Composable
private fun LibraryNoticeEffect(
    notice: LibraryNotice,
    host: SnackbarHostState,
    onEvent: (LibraryEvent) -> Unit,
) {
    val resources = LocalResources.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(notice, host) {
        val message = noticeMessage(resources = resources, notice = notice)

        host.currentSnackbarData?.dismiss()

        val result =
            host.showSnackbar(
                message = message,
                actionLabel = if (notice.isUndoable) resources.getString(R.string.library_undo) else null,
                duration = if (notice.isUndoable) SnackbarDuration.Long else SnackbarDuration.Short,
            )

        currentOnEvent(
            if (result == SnackbarResult.ActionPerformed) {
                LibraryEvent.NoticeUndone(notice)
            } else {
                LibraryEvent.NoticeDismissed(notice)
            },
        )
    }
}

private fun noticeMessage(
    resources: Resources,
    notice: LibraryNotice,
): String =
    when (notice) {
        is LibraryNotice.ReadMarked -> {
            resources.getString(
                if (notice.isRead) R.string.library_marked_as_read else R.string.library_marked_as_unread,
            )
        }

        is LibraryNotice.CategoriesSet -> {
            notice.movedTo?.let { name -> resources.getString(R.string.library_moved_to, name) }
                ?: resources.getString(R.string.library_categories_updated)
        }

        is LibraryNotice.Removed -> {
            resources.getString(R.string.library_removed_from_library)
        }

        is LibraryNotice.DownloadsDeleted -> {
            resources.getString(R.string.library_downloads_removed)
        }

        is LibraryNotice.DownloadsQueued -> {
            if (notice.count == 0) {
                resources.getString(R.string.library_no_unread_to_download)
            } else {
                resources.getQuantityString(R.plurals.library_downloading_chapters, notice.count, notice.count)
            }
        }
    }
