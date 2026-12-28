package eu.kanade.tachiyomi.ui.updater

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.markup.MarkupParser
import eu.kanade.tachiyomi.core.ui.markup.linkedMarkup
import eu.kanade.tachiyomi.data.updater.AppDownloadState
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val PERCENT = 100f

@Composable
fun AppUpdateDialog(
    viewModel: AppUpdateViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.dialog.collectAsStateWithLifecycle()

    state?.let { shown -> AppUpdateDialogContent(state = shown, onEvent = viewModel::onEvent, modifier = modifier) }
}

/** J2K's "New version available" dialog: the release notes with Download, then Install, or Skip. */
@Composable
fun AppUpdateDialogContent(
    state: AppUpdateDialogState,
    onEvent: (AppUpdateEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRunning = state.download is AppDownloadState.Running

    TachiAlertDialog(
        onDismissRequest = { onEvent(AppUpdateEvent.SkipClicked) },
        modifier = modifier,
        properties = DialogProperties(dismissOnBackPress = !isRunning, dismissOnClickOutside = !isRunning),
        title = { Text(text = stringResource(titleOf(state)), style = MaterialTheme.typography.headlineSmall) },
        text = { AppUpdateBody(state = state) },
        confirmButton = { AppUpdateConfirmButton(download = state.download, onEvent = onEvent) },
        dismissButton =
            if (isRunning) {
                null
            } else {
                {
                    TachiTextButton(onClick = { onEvent(AppUpdateEvent.SkipClicked) }) {
                        Text(stringResource(R.string.app_update_skip))
                    }
                }
            },
    )
}

private fun titleOf(state: AppUpdateDialogState): Int =
    when {
        state.isNightly -> R.string.app_update_available_nightly
        state.isBeta -> R.string.app_update_available_beta
        else -> R.string.app_update_available
    }

@Composable
private fun AppUpdateBody(state: AppUpdateDialogState) {
    Column(verticalArrangement = Arrangement.spacedBy(scaled(12.dp))) {
        Text(
            text = stringResource(R.string.app_update_version, state.version),
            style = MaterialTheme.typography.titleSmall,
        )

        if (state.notes.isNotEmpty()) {
            val notes = remember(state.notes) { MarkupParser.parse(raw = state.notes, withImages = false) }

            Text(
                text = linkedMarkup(notes),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
            )
        }

        when (val download = state.download) {
            is AppDownloadState.Running -> {
                Text(
                    text = stringResource(R.string.app_update_downloading_percent, download.percent),
                    style = MaterialTheme.typography.bodyMedium,
                )
                TachiLinearProgress(
                    progress = { download.percent / PERCENT },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            AppDownloadState.Failed -> {
                Text(
                    text = stringResource(R.string.app_update_download_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            AppDownloadState.Idle, is AppDownloadState.Ready -> {}
        }
    }
}

@Composable
private fun AppUpdateConfirmButton(
    download: AppDownloadState,
    onEvent: (AppUpdateEvent) -> Unit,
) {
    val (label, event) =
        when (download) {
            AppDownloadState.Idle, AppDownloadState.Failed -> {
                UiR.string.ui_download to
                    AppUpdateEvent.DownloadClicked
            }

            is AppDownloadState.Running -> {
                UiR.string.ui_cancel to AppUpdateEvent.CancelClicked
            }

            is AppDownloadState.Ready -> {
                R.string.app_update_install to AppUpdateEvent.InstallClicked
            }
        }

    TachiTextButton(onClick = { onEvent(event) }) {
        Text(stringResource(label))
    }
}

@Preview
@Composable
private fun AppUpdateDialogContentPreview() {
    TachiTheme(dynamicColor = false) {
        AppUpdateDialogContent(
            state =
                AppUpdateDialogState(
                    version = "v1.3.0",
                    notes = "- Faster library\n- Fixed the reader",
                    isNightly = false,
                    isBeta = false,
                    download = AppDownloadState.Running(percent = 40),
                ),
            onEvent = {},
        )
    }
}
