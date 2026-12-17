package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalResources
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.HistoryItem
import eu.kanade.tachiyomi.feature.recents.state.historyChapter
import kotlinx.coroutines.launch

/** A swipe removes the row's read date at once and offers to put it back. */
@Composable
internal fun rememberHistorySwipeRemoval(
    host: SnackbarHostState,
    onEvent: (HistoryEvent) -> Unit,
): (HistoryItem) -> Unit {
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    return remember(host, onEvent, resources) {
        { item ->
            val chapter = item.historyChapter

            onEvent(HistoryEvent.ChapterHistoryRemoved(work = item.work.key, chapterPath = chapter.path))
            scope.launch {
                host.currentSnackbarData?.dismiss()

                val result =
                    host.showSnackbar(
                        message = resources.getString(R.string.recents_history_removed),
                        actionLabel = resources.getString(R.string.recents_undo),
                        duration = SnackbarDuration.Long,
                    )

                if (result == SnackbarResult.ActionPerformed) {
                    onEvent(HistoryEvent.ChapterHistoryRestored(work = item.work.key, chapter = chapter))
                }
            }
        }
    }
}
