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
import eu.kanade.tachiyomi.feature.recents.state.RecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsLibraryNotice
import kotlinx.coroutines.launch
import eu.kanade.tachiyomi.core.ui.R as UiR

/** J2K's "Updating library" snackbar, whose Cancel stops the update it just started. */
@Composable
internal fun LibraryUpdateNoticeEffect(
    notice: RecentsLibraryNotice?,
    host: SnackbarHostState,
    onEvent: (RecentsEvent) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val latestOnEvent by rememberUpdatedState(onEvent)
    val updating = stringResource(R.string.recents_updating_library)
    val running = stringResource(R.string.recents_library_update_running)
    val cancel = stringResource(UiR.string.ui_cancel)

    SideEffect(notice) {
        if (notice != null) {
            scope.launch {
                val result =
                    when (notice) {
                        RecentsLibraryNotice.STARTED -> {
                            host.showSnackbar(
                                message = updating,
                                actionLabel = cancel,
                                duration = SnackbarDuration.Short,
                            )
                        }

                        RecentsLibraryNotice.ALREADY_RUNNING -> {
                            host.showSnackbar(message = running)
                        }
                    }

                if (result == SnackbarResult.ActionPerformed) latestOnEvent(RecentsEvent.LibraryUpdateCancelled)
            }

            latestOnEvent(RecentsEvent.LibraryUpdateNoticeShown)
        }
    }
}
