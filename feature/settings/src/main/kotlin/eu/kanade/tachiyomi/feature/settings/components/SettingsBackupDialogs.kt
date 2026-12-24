package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.backup.BackupRestoreCheck
import eu.kanade.tachiyomi.core.backup.BackupRestoreReport
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupAction
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupOption
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsRestoreCheck
import eu.kanade.tachiyomi.feature.settings.state.SettingsRestoreOption
import android.R as AndroidR

/** J2K's "What do you want to backup?": library entries stay ticked; sensitive settings carry their warning. */
@Composable
internal fun SettingsBackupCreateDialog(
    backup: SettingsBackupUiState,
    onAction: (SettingsBackupAction) -> Unit,
    onCreate: () -> Unit,
) {
    val options = backup.createOptions.orEmpty()

    TachiAlertDialog(
        onDismissRequest = { onAction(SettingsBackupAction.DialogDismissed) },
        title = { Text(text = stringResource(R.string.what_should_backup)) },
        text = {
            OptionList {
                SettingsBackupOption.entries.forEach { option ->
                    CheckOption(
                        label = stringResource(option.titleRes),
                        checked = option in options,
                        isEnabled = option != SettingsBackupOption.LIBRARY_ENTRIES,
                        onCheckedChange = { isChecked ->
                            onAction(SettingsBackupAction.CreateOptionChanged(option, isChecked))
                        },
                    )
                }

                if (SettingsBackupOption.PRIVATE_SETTINGS in options) {
                    Text(
                        text = stringResource(R.string.private_settings_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCreate) { Text(text = stringResource(R.string.create)) }
        },
        dismissButton = {
            TextButton(onClick = { onAction(SettingsBackupAction.DialogDismissed) }) {
                Text(text = stringResource(AndroidR.string.cancel))
            }
        },
    )
}

/** J2K's restore confirmation and "What do you want to restore?" in one dialog; Restore needs one option. */
@Composable
internal fun SettingsRestoreDialog(
    backup: SettingsBackupUiState,
    onAction: (SettingsBackupAction) -> Unit,
) {
    val options = backup.restoreOptions

    TachiAlertDialog(
        onDismissRequest = { onAction(SettingsBackupAction.DialogDismissed) },
        title = { Text(text = stringResource(R.string.what_should_restore)) },
        text = {
            OptionList {
                Text(text = stringResource(R.string.restore_content_full), style = MaterialTheme.typography.bodyMedium)
                MissingLists(check = backup.restoreCheck)
                SettingsRestoreOption.entries.forEach { option ->
                    CheckOption(
                        label = stringResource(option.titleRes),
                        checked = option in options,
                        onCheckedChange = { isChecked ->
                            onAction(SettingsBackupAction.RestoreOptionChanged(option, isChecked))
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAction(SettingsBackupAction.RestoreConfirmed) },
                enabled = options.isNotEmpty(),
            ) {
                Text(text = stringResource(R.string.restore))
            }
        },
        dismissButton = {
            TextButton(onClick = { onAction(SettingsBackupAction.DialogDismissed) }) {
                Text(text = stringResource(AndroidR.string.cancel))
            }
        },
    )
}

/** J2K's "Invalid backup file": a file that is not a backup, or one with no library entries. */
@Composable
internal fun SettingsInvalidBackupDialog(
    rejected: SettingsRestoreCheck,
    onDismiss: () -> Unit,
) {
    val message =
        when (rejected) {
            SettingsRestoreCheck.Empty -> stringResource(R.string.backup_has_no_manga)
            is SettingsRestoreCheck.Invalid -> rejected.message
            is SettingsRestoreCheck.Ready -> ""
        }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.invalid_backup_file)) },
        text = message.takeIf { it.isNotBlank() }?.let { text -> { Text(text = text) } },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(AndroidR.string.cancel)) }
        },
    )
}

/** What the restore brought back and each item it skipped, with the reason. */
@Composable
internal fun SettingsRestoreReportDialog(
    report: BackupRestoreReport,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.restore_completed)) },
        text = {
            OptionList {
                Text(
                    text =
                        pluralStringResource(
                            id = R.plurals.restore_completed_message,
                            count = report.restoredWorks,
                            report.restoredWorks,
                            report.ignored.size,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                )

                if (report.ignored.isNotEmpty()) {
                    Text(text = stringResource(R.string.restore_skipped), style = MaterialTheme.typography.titleSmall)
                    report.ignored.forEach { item ->
                        Text(
                            text = stringResource(R.string.restore_skipped_item, item.location, item.reason),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(AndroidR.string.ok)) }
        },
    )
}

/** A backup or restore that failed, with the error's own words when it has some. */
@Composable
internal fun SettingsBackupFailedDialog(
    isRestore: Boolean,
    message: String,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(if (isRestore) R.string.restore_error else R.string.backup_failed)) },
        text = message.takeIf { it.isNotBlank() }?.let { text -> { Text(text = text) } },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(AndroidR.string.ok)) }
        },
    )
}

// J2K's "Missing sources:" and "Trackers not logged into:" lists; an empty list shows nothing.
@Composable
private fun MissingLists(check: BackupRestoreCheck) {
    listOf(
        R.string.restore_missing_sources to check.missingSources,
        R.string.restore_missing_trackers to check.missingTrackers,
    ).forEach { (title, names) ->
        if (names.isNotEmpty()) {
            Text(text = stringResource(title), style = MaterialTheme.typography.titleSmall)
            names.forEach { name ->
                Text(
                    text = stringResource(R.string.restore_missing_item, name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun OptionList(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small),
    ) {
        content()
    }
}

@Composable
private fun CheckOption(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isEnabled: Boolean = true,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .toggleable(
                    value = checked,
                    enabled = isEnabled,
                    role = Role.Checkbox,
                    onValueChange = onCheckedChange,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = isEnabled)
        Spacer(modifier = Modifier.width(LocalTachiSpacing.current.small))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}
