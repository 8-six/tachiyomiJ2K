package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.overlays.RepoDeleteDialog
import eu.kanade.tachiyomi.feature.extensions.overlays.RepoEditDialog
import eu.kanade.tachiyomi.feature.extensions.state.ReposEvent
import eu.kanade.tachiyomi.feature.extensions.state.ReposMessage
import eu.kanade.tachiyomi.feature.extensions.state.ReposUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

@Composable
internal fun ReposDialogs(
    state: ReposUiState,
    onEvent: (ReposEvent) -> Unit,
) {
    state.editor?.let { editor -> RepoEditDialog(editor = editor, onEvent = onEvent) }
    state.removing?.let { repo -> RepoDeleteDialog(repo = repo, onEvent = onEvent) }
}

@Composable
internal fun ReposMessageEffect(
    message: ReposMessage,
    host: SnackbarHostState,
    onEvent: (ReposEvent) -> Unit,
) {
    val resources = LocalResources.current
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(message) {
        when (message) {
            is ReposMessage.Removed -> {
                val result =
                    host.showSnackbar(
                        message = resources.getString(R.string.repos_deleted),
                        actionLabel = resources.getString(UiR.string.ui_undo),
                        duration = SnackbarDuration.Long,
                    )

                latestOnEvent(ReposEvent.MessageShown)

                if (result == SnackbarResult.ActionPerformed) latestOnEvent(ReposEvent.RemoveUndone(message.repo))
            }

            ReposMessage.ChangeFailed -> {
                host.showSnackbar(message = resources.getString(R.string.repos_change_failed))
                latestOnEvent(ReposEvent.MessageShown)
            }
        }
    }
}
