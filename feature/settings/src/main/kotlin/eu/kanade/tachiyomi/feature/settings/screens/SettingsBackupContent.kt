package eu.kanade.tachiyomi.feature.settings.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.BACKUP_MIME
import eu.kanade.tachiyomi.feature.settings.components.SettingsActionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsAdvancedResultEffects
import eu.kanade.tachiyomi.feature.settings.components.SettingsBackupCreateDialog
import eu.kanade.tachiyomi.feature.settings.components.SettingsBackupFailedDialog
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsExportDatabaseRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsExportMessages
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsInvalidBackupDialog
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsRestoreDialog
import eu.kanade.tachiyomi.feature.settings.components.SettingsRestoreReportDialog
import eu.kanade.tachiyomi.feature.settings.components.SettingsRestoreRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsScaffold
import eu.kanade.tachiyomi.feature.settings.components.SettingsStorageSection
import eu.kanade.tachiyomi.feature.settings.components.launchPicker
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupAction
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupStatus
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.isAutomatic
import eu.kanade.tachiyomi.feature.settings.state.value
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * J2K's Settings > Backup and restore. [backup] is the manual backup, restore and database export, which [onAction]
 * drives; [fileName] and [databaseFileName] name the files the system creator suggests. [advanced] holds the caches of
 * the storage rows and the results of their cleanups.
 */
@Suppress("LongParameterList") // Page state, job state, two callbacks, the file names and the page's usual ones.
@Composable
fun SettingsBackupContent(
    state: SettingsUiState,
    backup: SettingsBackupUiState,
    onEvent: (SettingsEvent) -> Unit,
    onAction: (SettingsBackupAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
    fileName: () -> String = { "" },
    databaseFileName: () -> String = { "" },
    advanced: SettingsAdvancedUiState = SettingsAdvancedUiState(),
    onAdvancedEvent: (SettingsAdvancedEvent) -> Unit = {},
) {
    val context = LocalContext.current
    val marks = rememberSettingsMarks(state = state, onEvent = onEvent, highlightKey = highlightKey)
    val snackbars = remember { SnackbarHostState() }
    val createDocument =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME)) { uri ->
            uri?.let { picked -> context.keepAccess(picked) }
            onAction(SettingsBackupAction.CreateDocumentChosen(uri?.toString()))
        }

    val openFolder = rememberFolderPicker(onEvent)

    BackupMessages(backup = backup, snackbars = snackbars, onAction = onAction)
    SettingsExportMessages(backup = backup, snackbars = snackbars, onAction = onAction)
    SettingsAdvancedResultEffects(state = advanced, snackbars = snackbars, onEvent = onAdvancedEvent)

    SettingsScaffold(
        titleRes = R.string.settings_backup,
        onBack = onBack,
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbars) },
    ) { padding ->
        TachiCardGroups(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            SettingsActionRow(
                item = SettingsBackupItems.create,
                onClick = { onAction(SettingsBackupAction.CreateRequested) },
                marks = marks,
            )
            SettingsRestoreRow(backup = backup, onAction = onAction, marks = marks)
            SettingsExportDatabaseRow(backup = backup, onAction = onAction, marks = marks, fileName = databaseFileName)
            AutomaticSection(
                backup = state.backup,
                onEvent = onEvent,
                marks = marks,
                onPickFolder = { context.launchPicker { openFolder.launch(null) } },
            )
            SettingsInfoText(textRes = R.string.backup_info)
            SettingsStorageSection(
                downloads = state.downloads,
                chapterCacheBytes = advanced.chapterCacheBytes,
                onEvent = onEvent,
                onAdvancedEvent = onAdvancedEvent,
                marks = marks,
            )
        }
    }

    BackupDialogs(
        backup = backup,
        onAction = onAction,
        onCreate = {
            onAction(SettingsBackupAction.CreateConfirmed)
            context.launchPicker { createDocument.launch(fileName()) }
        },
    )
}

@Composable
private fun AutomaticSection(
    backup: SettingsBackupState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
    onPickFolder: () -> Unit,
) {
    SettingsCategory(titleRes = R.string.automatic_backups)
    ChoiceRow(
        row = SettingsBackupChoice.INTERVAL,
        choice =
            backupChoice(
                row = SettingsBackupChoice.INTERVAL,
                labels =
                    listOf(
                        R.string.manual,
                        R.string.every_6_hours,
                        R.string.every_12_hours,
                        R.string.daily,
                        R.string.every_2_days,
                        R.string.weekly,
                    ).map { label -> stringResource(label) },
                backup = backup,
            ),
        onEvent = onEvent,
        marks = marks,
    )

    // J2K shows where automatic backups go, and how many it keeps, only once they run.
    if (backup.isAutomatic) {
        SettingsActionRow(
            item = SettingsBackupItems.location,
            onClick = onPickFolder,
            marks = marks,
            summary =
                if (backup.isFileLocation) {
                    "${backup.location}/$AUTOMATIC_FOLDER\n${stringResource(R.string.backup_location_fallback)}"
                } else {
                    "${backup.location}/$AUTOMATIC_FOLDER"
                },
        )
        ChoiceRow(
            row = SettingsBackupChoice.SLOTS,
            choice =
                backupChoice(
                    row = SettingsBackupChoice.SLOTS,
                    labels = SettingsBackupChoice.SLOTS.values.map(Int::toString),
                    backup = backup,
                ),
            onEvent = onEvent,
            marks = marks,
        )
    }
}

@Composable
private fun ChoiceRow(
    row: SettingsBackupChoice,
    choice: SettingsChoice,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsChoiceRow(
        item = row.item,
        choice = choice,
        onSelect = { index -> onEvent(SettingsEvent.BackupChoiceChanged(row, row.values[index])) },
        marks = marks,
    )
}

// A plain function, not a composable: the label list would make a composable's parameters unstable.
private fun backupChoice(
    row: SettingsBackupChoice,
    labels: List<String>,
    backup: SettingsBackupState,
) = SettingsChoice(
    options = labels,
    // A value J2K never offers falls back to the first entry, as its list summary does.
    selectedIndex = row.values.indexOf(backup.value(row)).coerceAtLeast(0),
    defaultIndex = row.values.indexOf(row.default),
)

@Composable
private fun BackupDialogs(
    backup: SettingsBackupUiState,
    onAction: (SettingsBackupAction) -> Unit,
    onCreate: () -> Unit,
) {
    val status = backup.status

    when {
        backup.createOptions != null -> {
            SettingsBackupCreateDialog(backup = backup, onAction = onAction, onCreate = onCreate)
        }

        backup.restoreUri != null -> {
            SettingsRestoreDialog(backup = backup, onAction = onAction)
        }

        backup.rejectedRestore != null -> {
            SettingsInvalidBackupDialog(
                rejected = backup.rejectedRestore,
                onDismiss = { onAction(SettingsBackupAction.DialogDismissed) },
            )
        }

        status is SettingsBackupStatus.Restored -> {
            SettingsRestoreReportDialog(
                report = status.report,
                onDismiss = { onAction(SettingsBackupAction.ResultDismissed) },
            )
        }

        status is SettingsBackupStatus.Failed -> {
            SettingsBackupFailedDialog(
                isRestore = status.isRestore,
                message = status.message,
                onDismiss = { onAction(SettingsBackupAction.ResultDismissed) },
            )
        }
    }
}

// The short messages J2K showed as toasts: the job started, the backup is done, or one already runs.
@Composable
private fun BackupMessages(
    backup: SettingsBackupUiState,
    snackbars: SnackbarHostState,
    onAction: (SettingsBackupAction) -> Unit,
) {
    val currentOnAction by rememberUpdatedState(onAction)
    val busy = stringResource(R.string.backup_or_restore_in_progress)
    val creating = stringResource(R.string.creating_backup)
    val restoring = stringResource(R.string.restoring_backup)
    val created = stringResource(R.string.backup_created)

    LaunchedEffect(backup.isBusyMessageVisible) {
        if (backup.isBusyMessageVisible) {
            currentOnAction(SettingsBackupAction.BusyMessageShown)
            withContext(NonCancellable) {
                snackbars.showSnackbar(busy)
            }
        }
    }

    LaunchedEffect(backup.status) {
        val message =
            when (backup.status) {
                SettingsBackupStatus.Creating -> creating

                SettingsBackupStatus.Restoring -> restoring

                SettingsBackupStatus.Created -> created

                SettingsBackupStatus.Idle,
                is SettingsBackupStatus.Restored,
                is SettingsBackupStatus.Failed,
                -> null
            }

        // A created backup needs no dialog: the message is the whole result.
        if (backup.status == SettingsBackupStatus.Created) currentOnAction(SettingsBackupAction.ResultDismissed)
        if (message != null) withContext(NonCancellable) { snackbars.showSnackbar(message) }
    }
}

@Composable
private fun rememberFolderPicker(onEvent: (SettingsEvent) -> Unit): ManagedActivityResultLauncher<Uri?, Uri?> {
    val context = LocalContext.current

    return rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { picked ->
            context.keepAccess(picked)
            onEvent(SettingsEvent.BackupLocationChanged(picked.toString()))
        }
    }
}

// Automatic backups write to the folder long after the picker closed, and a manual backup runs after it too.
private fun Context.keepAccess(uri: Uri) {
    try {
        contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
    } catch (_: SecurityException) {
        // A provider that grants no lasting access still allows the write that follows the pick.
    }
}

private const val AUTOMATIC_FOLDER = "automatic"

@Preview
@Composable
private fun SettingsBackupPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsBackupContent(
            state =
                SettingsUiState(
                    backup =
                        SettingsBackupState(
                            choices = mapOf(SettingsBackupChoice.INTERVAL to 24),
                            location = "primary:TachiyomiJ2K/backup",
                        ),
                ),
            backup = SettingsBackupUiState(),
            onEvent = {},
            onAction = {},
            onBack = {},
        )
    }
}
