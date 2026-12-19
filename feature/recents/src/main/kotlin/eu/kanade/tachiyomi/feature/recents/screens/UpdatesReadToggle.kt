package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalResources
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.UpdatesEvent
import eu.kanade.tachiyomi.feature.recents.state.UpdatesItem
import kotlinx.coroutines.launch

/** A swipe flips the row's chapter between read and unread at once, as J2K, and offers to undo it. */
@Composable
internal fun rememberUpdatesReadToggle(
    host: SnackbarHostState,
    onEvent: (UpdatesEvent) -> Unit,
): (UpdatesItem) -> Unit {
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    return remember(host, onEvent, resources) {
        { item ->
            val isRead = !item.chapter.isRead
            val change =
                UpdatesEvent.ReadChanged(work = item.work.key, chapterPath = item.chapter.path, isRead = isRead)

            onEvent(change)
            scope.launch {
                host.currentSnackbarData?.dismiss()

                val result =
                    host.showSnackbar(
                        message =
                            resources.getString(
                                if (isRead) R.string.recents_marked_read else R.string.recents_marked_unread,
                            ),
                        actionLabel = resources.getString(R.string.recents_undo),
                        duration = SnackbarDuration.Long,
                    )

                if (result == SnackbarResult.ActionPerformed) onEvent(change.copy(isRead = !isRead))
            }
        }
    }
}
