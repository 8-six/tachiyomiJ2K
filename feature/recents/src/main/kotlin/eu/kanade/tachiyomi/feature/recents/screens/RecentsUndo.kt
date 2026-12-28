package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalResources
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.HistoryChapter
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.HistoryItem
import eu.kanade.tachiyomi.feature.recents.state.RecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsItem
import eu.kanade.tachiyomi.feature.recents.state.RecentsItemChapter
import kotlinx.coroutines.launch
import eu.kanade.tachiyomi.core.ui.R as UiR

/** Turns chapters read at once, or unread when all of them are read, and offers to undo it. */
@Composable
internal fun rememberReadToggle(
    host: SnackbarHostState,
    onEvent: (RecentsEvent) -> Unit,
): (RecentsItem, List<RecentsItemChapter>) -> Unit {
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    return remember(host, onEvent, resources) {
        { item, chapters ->
            val isRead = !chapters.all { chapter -> chapter.isRead }
            // Those that already were as asked stay so after an undo.
            val changed = chapters.filter { chapter -> chapter.isRead != isRead }
            val change =
                RecentsEvent.ReadChanged(
                    work = item.work.key,
                    chapterPaths = changed.map { chapter -> chapter.path },
                    isRead = isRead,
                )

            onEvent(change)
            scope.launch {
                val message = if (isRead) R.string.recents_marked_read else R.string.recents_marked_unread

                if (host.offersUndo(
                        message = resources.getString(message),
                        undo = resources.getString(UiR.string.ui_undo),
                    )
                ) {
                    onEvent(change.copy(isRead = !isRead))
                }
            }
        }
    }
}

/** Removes the read dates of chapters at once and offers to put them back. */
@Composable
internal fun rememberHistoryRemoval(
    host: SnackbarHostState,
    onEvent: (HistoryEvent) -> Unit,
): (HistoryItem, List<HistoryChapter>) -> Unit {
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    return remember(host, onEvent, resources) {
        { item, chapters ->
            val work = item.work.key

            onEvent(HistoryEvent.ChaptersRemoved(work = work, chapterPaths = chapters.map { chapter -> chapter.path }))
            scope.launch {
                val message = resources.getString(R.string.recents_history_removed)

                if (host.offersUndo(message, resources.getString(UiR.string.ui_undo))) {
                    onEvent(HistoryEvent.ChaptersRestored(work = work, chapters = chapters))
                }
            }
        }
    }
}

// Whether the user took the undo. The offer of the change before this one goes away.
private suspend fun SnackbarHostState.offersUndo(
    message: String,
    undo: String,
): Boolean {
    currentSnackbarData?.dismiss()

    return showSnackbar(message = message, actionLabel = undo, duration = SnackbarDuration.Long) ==
        SnackbarResult.ActionPerformed
}
