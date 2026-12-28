package eu.kanade.tachiyomi.ui.importlegacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportError
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportReport
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.R as UiR

@Composable
fun LegacyImportDialog(
    viewModel: LegacyImportViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LegacyImportDialogContent(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@Composable
fun LegacyImportDialogContent(
    state: LegacyImportUiState,
    onEvent: (LegacyImportEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state is LegacyImportUiState.Dismissed) {
        return
    }

    val dismissButton: (@Composable () -> Unit)? =
        if (state is LegacyImportUiState.Available) {
            {
                TachiTextButton(onClick = { onEvent(LegacyImportEvent.NotNowClicked) }) {
                    Text(stringResource(R.string.legacy_import_action_not_now))
                }
            }
        } else {
            null
        }

    val isImporting = state == LegacyImportUiState.Importing

    TachiAlertDialog(
        onDismissRequest = { onEvent(LegacyImportEvent.DismissRequested) },
        modifier = modifier,
        properties =
            DialogProperties(
                dismissOnBackPress = !isImporting,
                dismissOnClickOutside = !isImporting,
            ),
        title = {
            Text(
                text = stringResource(R.string.legacy_import_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = { LegacyImportBody(state = state) },
        confirmButton = { LegacyImportConfirmButton(state = state, onEvent = onEvent) },
        dismissButton = dismissButton,
    )
}

@Composable
private fun LegacyImportBody(state: LegacyImportUiState) {
    when (state) {
        LegacyImportUiState.Checking -> {
            LegacyImportProgress(message = stringResource(R.string.legacy_import_checking))
        }

        is LegacyImportUiState.Available -> {
            LegacyImportAvailable(works = state.works, categories = state.categories)
        }

        LegacyImportUiState.Importing -> {
            LegacyImportProgress(message = stringResource(R.string.legacy_import_importing))
        }

        is LegacyImportUiState.Done -> {
            LegacyImportDone(report = state.report)
        }

        is LegacyImportUiState.Failed -> {
            LegacyImportFailed(error = state.error)
        }

        LegacyImportUiState.NotFound -> {
            Text(
                text = stringResource(R.string.legacy_import_not_found),
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        LegacyImportUiState.Dismissed -> {}
    }
}

@Composable
private fun LegacyImportAvailable(
    works: Int,
    categories: Int,
) {
    Text(
        text =
            stringResource(
                R.string.legacy_import_body,
                pluralStringResource(
                    id = R.plurals.legacy_import_works,
                    count = works,
                    formatArgs = arrayOf<Any>(works),
                ),
                pluralStringResource(
                    id = R.plurals.legacy_import_categories,
                    count = categories,
                    formatArgs = arrayOf<Any>(categories),
                ),
            ),
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun LegacyImportDone(report: LegacyImportReport) {
    val ignoredCount = report.ignored.size

    Text(
        text =
            stringResource(
                R.string.legacy_import_done,
                pluralStringResource(
                    id = R.plurals.legacy_import_works,
                    count = report.works,
                    formatArgs = arrayOf<Any>(report.works),
                ),
                pluralStringResource(
                    id = R.plurals.legacy_import_chapters,
                    count = report.chapters,
                    formatArgs = arrayOf<Any>(report.chapters),
                ),
                pluralStringResource(
                    id = R.plurals.legacy_import_ignored,
                    count = ignoredCount,
                    formatArgs = arrayOf<Any>(ignoredCount),
                ),
            ),
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun LegacyImportFailed(error: LegacyImportError) {
    Text(
        text = stringResource(R.string.legacy_import_failed, legacyImportErrorReason(error)),
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun LegacyImportConfirmButton(
    state: LegacyImportUiState,
    onEvent: (LegacyImportEvent) -> Unit,
) {
    when (state) {
        is LegacyImportUiState.Available -> {
            TachiTextButton(onClick = { onEvent(LegacyImportEvent.ImportClicked) }) {
                Text(stringResource(R.string.legacy_import_action_import))
            }
        }

        is LegacyImportUiState.Done,
        is LegacyImportUiState.Failed,
        LegacyImportUiState.NotFound,
        -> {
            TachiTextButton(onClick = { onEvent(LegacyImportEvent.CloseClicked) }) {
                Text(stringResource(UiR.string.ui_close))
            }
        }

        LegacyImportUiState.Checking,
        LegacyImportUiState.Importing,
        LegacyImportUiState.Dismissed,
        -> {}
    }
}

@Composable
private fun LegacyImportProgress(
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(scaled(16.dp)),
    ) {
        TachiLoadingIndicator()
        Text(text = message, style = MaterialTheme.typography.bodyMedium)
    }
}

@ReadOnlyComposable
@Composable
private fun legacyImportErrorReason(error: LegacyImportError): String =
    when (error) {
        LegacyImportError.Locked -> {
            stringResource(R.string.legacy_import_error_locked)
        }

        LegacyImportError.Corrupt -> {
            stringResource(R.string.legacy_import_error_corrupt)
        }

        is LegacyImportError.UnsupportedVersion -> {
            stringResource(R.string.legacy_import_error_unsupported_version, error.version)
        }

        is LegacyImportError.MissingSchema -> {
            stringResource(R.string.legacy_import_error_missing_schema)
        }

        is LegacyImportError.Io -> {
            stringResource(R.string.legacy_import_error_io)
        }

        is LegacyImportError.InvalidData -> {
            stringResource(R.string.legacy_import_error_invalid_data)
        }
    }

@Preview
@Composable
private fun LegacyImportPreview() {
    TachiTheme(dynamicColor = false) {
        LegacyImportDialogContent(
            state = LegacyImportUiState.Available(works = 12, categories = 3),
            onEvent = {},
        )
    }
}
