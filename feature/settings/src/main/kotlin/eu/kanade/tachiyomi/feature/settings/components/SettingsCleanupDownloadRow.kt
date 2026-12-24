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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsStorageItems
import android.R as AndroidR

const val SETTINGS_CLEAN_DOWNLOADS_CONFIRM_TAG = "settings_clean_downloads_confirm"
const val SETTINGS_CLEAN_DOWNLOADS_OPTION_TAG = "settings_clean_downloads_option_"

/** J2K's Clean up downloaded chapters row and its multi-choice dialog: orphaned is always on. */
@Composable
internal fun SettingsCleanupDownloadRow(
    onEvent: (SettingsAdvancedEvent) -> Unit,
    marks: SettingsMarks,
) {
    var isDialogOpen by rememberSaveable { mutableStateOf(false) }

    SettingsActionRow(
        item = SettingsStorageItems.cleanDownloadedChapters,
        onClick = { isDialogOpen = true },
        marks = marks,
    )

    if (isDialogOpen) {
        CleanDownloadsDialog(
            onConfirm = { deleteRead, deleteNonFavorite ->
                isDialogOpen = false
                onEvent(
                    SettingsAdvancedEvent.CleanDownloadedChaptersRequested(
                        isDeletingRead = deleteRead,
                        isDeletingNonFavorite = deleteNonFavorite,
                    ),
                )
            },
            onDismiss = { isDialogOpen = false },
        )
    }
}

@Composable
private fun CleanDownloadsDialog(
    onConfirm: (deleteRead: Boolean, deleteNonFavorite: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val options =
        listOf(
            stringResource(R.string.clean_orphaned_downloads),
            stringResource(R.string.clean_read_downloads),
            stringResource(R.string.clean_read_manga_not_in_library),
        )
    var picked by remember { mutableStateOf(options.indices.toSet()) }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.clean_up_downloaded_chapters)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small),
            ) {
                options.forEachIndexed { index, option ->
                    CleanupOption(
                        option = option,
                        checked = index in picked,
                        isEnabled = index != 0,
                        tag = "$SETTINGS_CLEAN_DOWNLOADS_OPTION_TAG$index",
                        onCheckedChange = { checked ->
                            picked = if (checked) picked + index else picked - index
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(1 in picked, 2 in picked) },
                modifier = Modifier.heightIn(min = 48.dp).testTag(SETTINGS_CLEAN_DOWNLOADS_CONFIRM_TAG),
            ) {
                Text(text = stringResource(AndroidR.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(text = stringResource(AndroidR.string.cancel))
            }
        },
    )
}

@Composable
private fun CleanupOption(
    option: String,
    checked: Boolean,
    isEnabled: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .testTag(tag)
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
        Text(text = option, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}
