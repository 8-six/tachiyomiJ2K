package eu.kanade.tachiyomi.feature.settings.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupAction
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsExportStatus
import eu.kanade.tachiyomi.feature.settings.state.isRunning
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

@Composable
internal fun SettingsRestoreRow(
    backup: SettingsBackupUiState,
    onAction: (SettingsBackupAction) -> Unit,
    marks: SettingsMarks,
) {
    val context = LocalContext.current
    val openBackup =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            onAction(SettingsBackupAction.RestoreFileChosen(uri?.toString()))
        }

    SettingsActionRow(
        item = SettingsBackupItems.restore,
        onClick = {
            onAction(SettingsBackupAction.RestoreRequested)

            if (!backup.status.isRunning) context.launchPicker { openBackup.launch(arrayOf(ANY_MIME)) }
        },
        marks = marks,
    )
}

// J2K's fork exports the whole database next to the backup rows, with the same file creator.
@Composable
internal fun SettingsExportDatabaseRow(
    backup: SettingsBackupUiState,
    onAction: (SettingsBackupAction) -> Unit,
    marks: SettingsMarks,
    fileName: () -> String,
) {
    val context = LocalContext.current
    val createDocument =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME)) { uri ->
            onAction(SettingsBackupAction.ExportDocumentChosen(uri?.toString()))
        }

    SettingsActionRow(
        item = SettingsBackupItems.exportDatabase,
        onClick = {
            onAction(SettingsBackupAction.ExportRequested)

            if (backup.export != SettingsExportStatus.Exporting) {
                context.launchPicker { createDocument.launch(fileName()) }
            }
        },
        marks = marks,
    )
}

// J2K's export toasts: the copy started, it is written, or it failed with the error's words.
@Composable
internal fun SettingsExportMessages(
    backup: SettingsBackupUiState,
    snackbars: SnackbarHostState,
    onAction: (SettingsBackupAction) -> Unit,
) {
    val currentOnAction by rememberUpdatedState(onAction)
    val exporting = stringResource(R.string.exporting_database)
    val exported = stringResource(R.string.database_exported)
    val failure = (backup.export as? SettingsExportStatus.Failed)?.message.orEmpty()
    val failed = stringResource(R.string.database_export_failed, failure)

    LaunchedEffect(backup.isExportBusyMessageVisible) {
        if (backup.isExportBusyMessageVisible) {
            currentOnAction(SettingsBackupAction.BusyMessageShown)
            withContext(NonCancellable) {
                snackbars.showSnackbar(exporting)
            }
        }
    }

    LaunchedEffect(backup.export) {
        val export = backup.export
        val message =
            when (export) {
                SettingsExportStatus.Idle -> null
                SettingsExportStatus.Exporting -> exporting
                SettingsExportStatus.Exported -> exported
                is SettingsExportStatus.Failed -> failed
            }

        // A finished export needs no dialog: the message is the whole result, so the app can forget it.
        if (export == SettingsExportStatus.Exported || export is SettingsExportStatus.Failed) {
            currentOnAction(SettingsBackupAction.ExportResultShown)
        }

        if (message != null) {
            snackbars.showSnackbar(
                message = message,
                duration = if (export is SettingsExportStatus.Failed) SnackbarDuration.Long else SnackbarDuration.Short,
            )
        }
    }
}

// The picker may be missing on stripped-down systems, as J2K's file_picker_error says.
internal fun Context.launchPicker(launch: () -> Unit) {
    try {
        launch()
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.file_picker_error, Toast.LENGTH_LONG).show()
    }
}

internal const val BACKUP_MIME = "application/octet-stream"
private const val ANY_MIME = "*/*"
