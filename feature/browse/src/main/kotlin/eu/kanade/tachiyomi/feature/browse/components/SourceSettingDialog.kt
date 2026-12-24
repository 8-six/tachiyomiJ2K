package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.domain.browse.SourceSettingOption
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsEvent
import android.R as AndroidR

const val SOURCE_SETTING_CONFIRM_TAG = "source_setting_confirm"
const val SOURCE_SETTING_TEXT_FIELD_TAG = "source_setting_text_field"

private val OptionSpacing = 16.dp

/** The tag of one option in a list setting's dialog. */
fun sourceSettingOptionTag(value: String): String = "source_setting_option_$value"

/** The dialog of a list or text setting; switches, checkboxes and plain text have none. */
@Composable
internal fun SourceSettingDialog(
    item: SourceSettingItem,
    onEvent: (SourceSettingsEvent) -> Unit,
) {
    val onDismiss = { onEvent(SourceSettingsEvent.DialogDismissed) }
    val onChange = { change: SourceSettingChange -> onEvent(SourceSettingsEvent.Changed(change)) }

    when (item) {
        is SourceSettingItem.Select -> {
            SelectDialog(item = item, onChange = onChange, onDismiss = onDismiss)
        }

        is SourceSettingItem.MultiSelect -> {
            MultiSelectDialog(item = item, onChange = onChange, onDismiss = onDismiss)
        }

        is SourceSettingItem.EditText -> {
            EditTextDialog(item = item, onChange = onChange, onDismiss = onDismiss)
        }

        is SourceSettingItem.Text,
        is SourceSettingItem.Switch,
        is SourceSettingItem.Checkbox,
        -> {
            // These change in place or are read only.
        }
    }
}

// As Android's list preference: picking an option stores it and closes the dialog.
@Composable
private fun SelectDialog(
    item: SourceSettingItem.Select,
    onChange: (SourceSettingChange) -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = item.title) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(text = stringResource(AndroidR.string.cancel)) } },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                item.options.forEach { option ->
                    OptionRow(
                        option = option,
                        isSelected = option.value == item.value,
                        role = Role.RadioButton,
                        onClick = { onChange(SourceSettingChange.Selected(key = item.key, value = option.value)) },
                    )
                }
            }
        },
    )
}

@Composable
private fun MultiSelectDialog(
    item: SourceSettingItem.MultiSelect,
    onChange: (SourceSettingChange) -> Unit,
    onDismiss: () -> Unit,
) {
    var values by rememberSaveable(item.key) { mutableStateOf(item.values.toList()) }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = item.title) },
        confirmButton = {
            TextButton(
                onClick = { onChange(SourceSettingChange.MultiSelected(key = item.key, values = values.toSet())) },
                modifier = Modifier.testTag(SOURCE_SETTING_CONFIRM_TAG),
            ) {
                Text(text = stringResource(AndroidR.string.ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = stringResource(AndroidR.string.cancel)) } },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                item.options.forEach { option ->
                    OptionRow(
                        option = option,
                        isSelected = option.value in values,
                        role = Role.Checkbox,
                        onClick = {
                            values = if (option.value in values) values - option.value else values + option.value
                        },
                    )
                }
            }
        },
    )
}

@Composable
private fun EditTextDialog(
    item: SourceSettingItem.EditText,
    onChange: (SourceSettingChange) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable(item.key) { mutableStateOf(item.text) }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = item.title) },
        confirmButton = {
            TextButton(
                onClick = { onChange(SourceSettingChange.TextChanged(key = item.key, text = text)) },
                modifier = Modifier.testTag(SOURCE_SETTING_CONFIRM_TAG),
            ) {
                Text(text = stringResource(AndroidR.string.ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = stringResource(AndroidR.string.cancel)) } },
        text = {
            TachiTextField(
                value = text,
                onValueChange = { value -> text = value },
                modifier = Modifier.fillMaxWidth().testTag(SOURCE_SETTING_TEXT_FIELD_TAG),
            )
        },
    )
}

@Composable
private fun OptionRow(
    option: SourceSettingOption,
    isSelected: Boolean,
    role: Role,
    onClick: () -> Unit,
) {
    val selection =
        if (role == Role.RadioButton) {
            Modifier.selectable(selected = isSelected, role = role, onClick = onClick)
        } else {
            Modifier.toggleable(value = isSelected, role = role) { onClick() }
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .then(selection)
                .testTag(sourceSettingOptionTag(option.value)),
        horizontalArrangement = Arrangement.spacedBy(OptionSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (role == Role.RadioButton) {
            RadioButton(selected = isSelected, onClick = null)
        } else {
            Checkbox(checked = isSelected, onCheckedChange = null)
        }

        Text(text = option.label, style = MaterialTheme.typography.bodyLarge)
    }
}
