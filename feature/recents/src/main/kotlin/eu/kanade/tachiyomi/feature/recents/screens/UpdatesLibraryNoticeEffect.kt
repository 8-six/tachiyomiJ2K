package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.UpdatesEvent
import eu.kanade.tachiyomi.feature.recents.state.UpdatesLibraryNotice

/** J2K's "Updating library" snackbar, whose Cancel stops the update it just started. */
@Composable
internal fun UpdatesLibraryNoticeEffect(
    notice: UpdatesLibraryNotice?,
    host: SnackbarHostState,
    onEvent: (UpdatesEvent) -> Unit,
) {
    val currentOnEvent by rememberUpdatedState(onEvent)
    val updating = stringResource(R.string.recents_updating_library)
    val running = stringResource(R.string.recents_library_update_running)
    val cancel = stringResource(R.string.recents_cancel)

    LaunchedEffect(notice) {
        if (notice != null) {
            val result =
                when (notice) {
                    UpdatesLibraryNotice.STARTED -> {
                        host.showSnackbar(message = updating, actionLabel = cancel, duration = SnackbarDuration.Short)
                    }

                    UpdatesLibraryNotice.ALREADY_RUNNING -> {
                        host.showSnackbar(message = running)
                    }
                }

            if (result == SnackbarResult.ActionPerformed) currentOnEvent(UpdatesEvent.LibraryUpdateCancelled)

            // Cleared only once shown: clearing restarts this effect, which would take the snackbar down early.
            currentOnEvent(UpdatesEvent.LibraryUpdateNoticeShown)
        }
    }
}
