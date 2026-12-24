package eu.kanade.tachiyomi.feature.settings.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceButtons
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsItem

/** Marks the card of a choice whose options sit on it. */
internal const val SETTINGS_CHOICE_TAG = "settings_choice"

private val INLINE_OPTIONS = 2..3
private const val INLINE_OPTION_LENGTH = 12

@Composable
internal fun SettingsChoiceRow(
    item: SettingsItem,
    choice: SettingsChoice,
    onSelect: (Int) -> Unit,
    marks: SettingsMarks,
    modifier: Modifier = Modifier,
) {
    // A few short options sit on the card as a connected button group; longer lists open a dialog.
    val isInline = choice.options.size in INLINE_OPTIONS && choice.options.all { it.length <= INLINE_OPTION_LENGTH }

    SettingsHighlight(isHighlighted = item.key == marks.highlightKey, modifier = modifier) {
        if (isInline) {
            Column(modifier = Modifier.fillMaxWidth().tachiCard().testTag(SETTINGS_CHOICE_TAG)) {
                SettingsChoiceHeader(item = item, choice = choice, marks = marks, isValueShown = false)

                TachiChoiceButtons(options = choice.options, selected = choice.selectedIndex, onSelect = onSelect)
            }
        } else {
            SettingsDialogChoiceRow(item = item, choice = choice, onSelect = onSelect, marks = marks)
        }
    }
}

@Composable
private fun SettingsDialogChoiceRow(
    item: SettingsItem,
    choice: SettingsChoice,
    onSelect: (Int) -> Unit,
    marks: SettingsMarks,
) {
    var isDialogOpen by remember { mutableStateOf(false) }

    SettingsChoiceHeader(
        item = item,
        choice = choice,
        marks = marks,
        isValueShown = true,
        modifier = Modifier.clickable(role = Role.Button, onClick = { isDialogOpen = true }),
    )

    if (isDialogOpen) {
        SettingsChoiceDialog(
            titleRes = item.titleRes,
            choice = choice,
            onSelect = { index ->
                isDialogOpen = false
                onSelect(index)
            },
            onDismiss = { isDialogOpen = false },
        )
    }
}

@Composable
private fun SettingsChoiceHeader(
    item: SettingsItem,
    choice: SettingsChoice,
    marks: SettingsMarks,
    isValueShown: Boolean,
    modifier: Modifier = Modifier,
) {
    val isModified = item.key in marks.modifiedKeys
    val value = choice.options.getOrElse(choice.selectedIndex) { "" }.takeIf { isValueShown }

    SettingsListItem(
        supportingContent =
            if (item.summaryRes == null && value == null) {
                null
            } else {
                {
                    Column {
                        item.summaryRes?.let { summary ->
                            Text(text = stringResource(summary))
                        }

                        value?.let { selected ->
                            Text(
                                text = selected,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            },
        trailingContent =
            if (isModified) {
                {
                    RestoreButton(
                        item = item,
                        defaultLabel = choice.options.getOrNull(choice.defaultIndex),
                        marks = marks,
                    )
                }
            } else {
                null
            },
        modifier = modifier.fillMaxWidth(),
        // Only the row that opens a dialog is a button; the options below the other one are.
        minHeight = if (isValueShown) LocalTachiSpacing.current.rowHeight else 0.dp,
    ) {
        SettingsTitle(item = item, isModified = isModified)
    }
}

@Composable
private fun SettingsChoiceDialog(
    @StringRes titleRes: Int,
    choice: SettingsChoice,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(titleRes)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small),
            ) {
                choice.options.forEachIndexed { index, option ->
                    ChoiceOption(
                        option = option,
                        selected = index == choice.selectedIndex,
                        onSelect = { onSelect(index) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
private fun ChoiceOption(
    option: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .selectable(
                    selected = selected,
                    role = Role.RadioButton,
                    onClick = onSelect,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(modifier = Modifier.width(spacing.small))
        Text(
            text = option,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
    }
}

@Suppress("LongParameterList") // The row mirrors the M3 Switch, with the marks and an enabled state.
@Composable
internal fun SettingsSwitchRow(
    item: SettingsItem,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    marks: SettingsMarks,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** Holds the restore button's room while there is none, so switching does not rewrap the summary. */
    keepsRestoreRoom: Boolean = false,
) {
    val isModified = item.key in marks.modifiedKeys

    SettingsHighlight(isHighlighted = item.key == marks.highlightKey, modifier = modifier) {
        SettingsListItem(
            supportingContent =
                item.summaryRes?.let { summary ->
                    { Text(text = stringResource(summary)) }
                },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isModified) {
                        // A changed switch is off its default, so the default is the other position.
                        val defaultLabel = stringResource(if (checked) R.string.switch_off else R.string.switch_on)

                        RestoreButton(item = item, defaultLabel = defaultLabel, marks = marks)
                    } else if (keepsRestoreRoom) {
                        Spacer(modifier = Modifier.size(TachiTokens.TouchTarget))
                    }

                    TachiSwitch(checked = checked, enabled = enabled)
                }
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = TachiTokens.TouchTarget)
                    .toggleable(
                        value = checked,
                        enabled = enabled,
                        role = Role.Switch,
                        onValueChange = onCheckedChange,
                    ),
        ) {
            SettingsTitle(item = item, isModified = isModified)
        }
    }
}

/** A row that runs an action, such as opening a system page. It holds no value, so it has no default. */
@Suppress("LongParameterList") // Edit categories words its title and summary from the category count.
@Composable
internal fun SettingsActionRow(
    item: SettingsItem,
    onClick: () -> Unit,
    marks: SettingsMarks,
    modifier: Modifier = Modifier,
    summary: String? = item.summaryRes?.let { res -> stringResource(res) },
    title: String = stringResource(item.titleRes),
) {
    SettingsHighlight(isHighlighted = item.key == marks.highlightKey, modifier = modifier) {
        SettingsListItem(
            supportingContent = summary?.let { text -> { Text(text = text) } },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = TachiTokens.TouchTarget)
                    .clickable(role = Role.Button, onClick = onClick),
        ) {
            Text(text = title)
        }
    }
}

/** The title above a control that is not a list row, such as a theme picker, with its mark and restore button. */
@Suppress("LongParameterList") // The same marks as every row, with the value the control shows.
@Composable
internal fun SettingsLabelRow(
    item: SettingsItem,
    defaultLabel: String?,
    marks: SettingsMarks,
    modifier: Modifier = Modifier,
    value: String? = null,
) {
    val isModified = item.key in marks.modifiedKeys

    SettingsHighlight(isHighlighted = item.key == marks.highlightKey, modifier = modifier) {
        SettingsListItem(
            supportingContent =
                value?.let { text -> { Text(text = text, color = MaterialTheme.colorScheme.primary) } },
            trailingContent =
                if (isModified) {
                    { RestoreButton(item = item, defaultLabel = defaultLabel, marks = marks) }
                } else {
                    null
                },
        ) {
            SettingsTitle(item = item, isModified = isModified)
        }
    }
}
