package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCheckRow
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceSheet
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsEvent
import android.R as AndroidR

const val SOURCE_SETTING_CONFIRM_TAG = "source_setting_confirm"
const val SOURCE_SETTING_TEXT_FIELD_TAG = "source_setting_text_field"

/** The tag of one option in the dialog of a setting that takes several. */
fun sourceSettingOptionTag(value: String): String = "source_setting_option_$value"

/** The sheet or dialog of a list or text setting; switches, checkboxes and plain text have none. */
@Composable
internal fun SourceSettingDialog(
    item: SourceSettingItem,
    onEvent: (SourceSettingsEvent) -> Unit,
) {
    val onDismiss = { onEvent(SourceSettingsEvent.DialogDismissed) }
    val onChange = { change: SourceSettingChange -> onEvent(SourceSettingsEvent.Changed(change)) }

    when (item) {
        is SourceSettingItem.Select -> {
            TachiChoiceSheet(
                title = item.title,
                options = item.options.map { option -> option.label },
                selected = item.options.indexOfFirst { option -> option.value == item.value },
                onSelect = { index ->
                    onChange(SourceSettingChange.Selected(key = item.key, value = item.options[index].value))
                },
                onDismiss = onDismiss,
            )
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
                    TachiCheckRow(
                        isChecked = option.value in values,
                        onCheckedChange = { isChecked ->
                            values = if (isChecked) values + option.value else values - option.value
                        },
                        modifier = Modifier.testTag(sourceSettingOptionTag(option.value)),
                    ) {
                        Text(text = option.label)
                    }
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
