package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCheckRow
import eu.kanade.tachiyomi.core.ui.components.TachiRadioRow
import eu.kanade.tachiyomi.core.ui.components.TachiRowStyle
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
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
        confirmButton = {
            TachiTextButton(onClick = onDismiss) { Text(text = stringResource(AndroidR.string.cancel)) }
        },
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
            TachiTextButton(
                onClick = { onChange(SourceSettingChange.MultiSelected(key = item.key, values = values.toSet())) },
                modifier = Modifier.testTag(SOURCE_SETTING_CONFIRM_TAG),
            ) {
                Text(text = stringResource(AndroidR.string.ok))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) { Text(text = stringResource(AndroidR.string.cancel)) }
        },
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
            TachiTextButton(
                onClick = { onChange(SourceSettingChange.TextChanged(key = item.key, text = text)) },
                modifier = Modifier.testTag(SOURCE_SETTING_CONFIRM_TAG),
            ) {
                Text(text = stringResource(AndroidR.string.ok))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) { Text(text = stringResource(AndroidR.string.cancel)) }
        },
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
    val tagged = Modifier.testTag(sourceSettingOptionTag(option.value))
    val style = TachiRowStyle(gap = OptionSpacing)
    val label: @Composable RowScope.() -> Unit = {
        Text(text = option.label, style = MaterialTheme.typography.bodyLarge)
    }

    if (role == Role.RadioButton) {
        TachiRadioRow(isSelected = isSelected, onClick = onClick, modifier = tagged, style = style, content = label)
    } else {
        TachiCheckRow(
            isChecked = isSelected,
            onCheckedChange = { onClick() },
            modifier = tagged,
            style = style,
            content = label,
        )
    }
}
