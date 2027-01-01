package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiSettingRow
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.domain.browse.SourceSettingOption
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsEvent

// Material's opacity for disabled content.
private const val DISABLED_ALPHA = 0.38f

/** One source setting: switches and checkboxes change in place, lists open a sheet and text a dialog. */
@Composable
internal fun SourceSettingRow(
    item: SourceSettingItem,
    onEvent: (SourceSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rowModifier =
        modifier
            .settingAction(item = item, onEvent = onEvent)
            .alpha(if (item.isEnabled) 1f else DISABLED_ALPHA)
    val value = chosenLabel(item)?.takeIf(String::isNotBlank)
    val supporting = item.summary?.takeIf(String::isNotBlank) ?: value

    TachiSettingRow(
        modifier = rowModifier,
        supportingContent =
            supporting?.let { text ->
                {
                    Text(
                        text = text,
                        color = if (text == value) MaterialTheme.colorScheme.primary else Color.Unspecified,
                    )
                }
            },
        trailingContent = { SettingControl(item) },
        isOnCard = true,
    ) {
        Text(text = item.title)
    }
}

private fun Modifier.settingAction(
    item: SourceSettingItem,
    onEvent: (SourceSettingsEvent) -> Unit,
): Modifier =
    when (item) {
        is SourceSettingItem.Switch -> {
            toggleable(value = item.isChecked, enabled = item.isEnabled, role = Role.Switch) { isChecked ->
                onEvent(SourceSettingsEvent.Changed(SourceSettingChange.Checked(key = item.key, isChecked = isChecked)))
            }
        }

        is SourceSettingItem.Checkbox -> {
            toggleable(value = item.isChecked, enabled = item.isEnabled, role = Role.Checkbox) { isChecked ->
                onEvent(SourceSettingsEvent.Changed(SourceSettingChange.Checked(key = item.key, isChecked = isChecked)))
            }
        }

        is SourceSettingItem.Select,
        is SourceSettingItem.MultiSelect,
        is SourceSettingItem.EditText,
        -> {
            clickable(enabled = item.isEnabled) { onEvent(SourceSettingsEvent.DialogOpened(item.key)) }
        }

        is SourceSettingItem.Text -> {
            this
        }
    }

@Composable
private fun SettingControl(item: SourceSettingItem) {
    when (item) {
        is SourceSettingItem.Switch -> {
            TachiSwitch(
                checked = item.isChecked,
                enabled = item.isEnabled,
            )
        }

        is SourceSettingItem.Checkbox -> {
            TachiCheckbox(
                checked = item.isChecked,
                enabled = item.isEnabled,
            )
        }

        is SourceSettingItem.Text,
        is SourceSettingItem.Select,
        is SourceSettingItem.MultiSelect,
        is SourceSettingItem.EditText,
        -> {
            // The row itself opens the dialog, or does nothing for plain text.
        }
    }
}

// Typed text is never shown: it is often a password or token.
private fun chosenLabel(item: SourceSettingItem): String? =
    when (item) {
        is SourceSettingItem.Select -> item.options.firstOrNull { option -> option.value == item.value }?.label

        is SourceSettingItem.MultiSelect -> selectedLabels(item)

        is SourceSettingItem.Text,
        is SourceSettingItem.EditText,
        is SourceSettingItem.Switch,
        is SourceSettingItem.Checkbox,
        -> null
    }

private fun selectedLabels(item: SourceSettingItem.MultiSelect): String =
    item.options
        .filter { option -> option.value in item.values }
        .joinToString { option -> option.label }

@Preview(widthDp = 360)
@Composable
private fun SourceSettingRowPreview() {
    TachiTheme(dynamicColor = false) {
        SourceSettingRow(
            item =
                SourceSettingItem.Select(
                    key = "quality",
                    title = "Image quality",
                    options = listOf(SourceSettingOption(label = "Data saver", value = "low")),
                    value = "low",
                ),
            onEvent = {},
        )
    }
}
