package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.RecentsPageEvent
import eu.kanade.tachiyomi.feature.recents.state.UpdatesLibraryNotice
import kotlinx.coroutines.launch

/**
 * J2K's "Updating library" snackbar, whose Cancel stops the update it just started. It outlives a change of mode,
 * so the notice is cleared at once and Cancel goes to the mode that asked for the update.
 */
@Composable
internal fun LibraryUpdateNoticeEffect(
    notice: UpdatesLibraryNotice?,
    host: SnackbarHostState,
    onEvent: (RecentsPageEvent) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val latestOnEvent by rememberUpdatedState(onEvent)
    val updating = stringResource(R.string.recents_updating_library)
    val running = stringResource(R.string.recents_library_update_running)
    val cancel = stringResource(R.string.recents_cancel)

    SideEffect(notice) {
        if (notice != null) {
            val send = latestOnEvent

            scope.launch {
                val result =
                    when (notice) {
                        UpdatesLibraryNotice.STARTED -> {
                            host.showSnackbar(
                                message = updating,
                                actionLabel = cancel,
                                duration = SnackbarDuration.Short,
                            )
                        }

                        UpdatesLibraryNotice.ALREADY_RUNNING -> {
                            host.showSnackbar(message = running)
                        }
                    }

                if (result == SnackbarResult.ActionPerformed) send(RecentsPageEvent.LibraryUpdateCancelled)
            }

            send(RecentsPageEvent.LibraryUpdateNoticeShown)
        }
    }
}
