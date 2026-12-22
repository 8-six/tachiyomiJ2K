package eu.kanade.tachiyomi.feature.settings.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ListItem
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.settings.state.SettingsItem
import android.R as AndroidR

/** J2K's multi-select list preference: the picked labels under the title, checkboxes in a dialog. */
@Composable
internal fun SettingsMultiChoiceRow(
    item: SettingsItem,
    choice: SettingsMultiChoice,
    onConfirm: (Set<Int>) -> Unit,
    marks: SettingsMarks,
    modifier: Modifier = Modifier,
) {
    var isDialogOpen by rememberSaveable { mutableStateOf(false) }
    val isModified = item.key in marks.modifiedKeys

    SettingsHighlight(isHighlighted = item.key == marks.highlightKey, modifier = modifier) {
        ListItem(
            colors = tachiItemColors(),
            supportingContent = {
                Text(
                    text = choice.label(choice.selectedIndices),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            },
            trailingContent =
                if (isModified) {
                    {
                        RestoreButton(item = item, defaultLabel = choice.label(choice.defaultIndices), marks = marks)
                    }
                } else {
                    null
                },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = TachiTokens.TouchTarget)
                    .clickable(role = Role.Button, onClick = { isDialogOpen = true }),
        ) {
            SettingsTitle(item = item, isModified = isModified)
        }
    }

    if (isDialogOpen) {
        SettingsMultiChoiceDialog(
            titleRes = item.titleRes,
            choice = choice,
            onConfirm = { indices ->
                isDialogOpen = false
                onConfirm(indices)
            },
            onDismiss = { isDialogOpen = false },
        )
    }
}

@Composable
private fun SettingsMultiChoiceDialog(
    @StringRes titleRes: Int,
    choice: SettingsMultiChoice,
    onConfirm: (Set<Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    var picked by remember(choice.selectedIndices) { mutableStateOf(choice.selectedIndices) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(titleRes)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small),
            ) {
                choice.options.forEachIndexed { index, option ->
                    CheckOption(
                        option = option,
                        checked = index in picked,
                        onCheckedChange = { isChecked -> picked = if (isChecked) picked + index else picked - index },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(picked) }) {
                Text(text = stringResource(AndroidR.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(AndroidR.string.cancel))
            }
        },
    )
}

@Composable
private fun CheckOption(
    option: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(modifier = Modifier.width(LocalTachiSpacing.current.small))
        Text(text = option, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}
