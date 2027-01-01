package eu.kanade.tachiyomi.feature.tracking.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceButtons
import eu.kanade.tachiyomi.core.ui.components.TachiGroupTitle
import eu.kanade.tachiyomi.core.ui.components.TachiRestoreButton
import eu.kanade.tachiyomi.core.ui.components.TachiSettingInfo
import eu.kanade.tachiyomi.core.ui.components.TachiSettingRow
import eu.kanade.tachiyomi.core.ui.components.TachiSettingTitle
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.core.ui.R as UiR

/** A settings category title, as J2K's preference categories. */
@Composable
internal fun SettingsCategory(
    @StringRes titleRes: Int,
) {
    TachiGroupTitle(title = stringResource(titleRes))
}

/** A switch, with J2K's mark and restore button while it is off its [default]. */
@Suppress("LongParameterList") // The row mirrors the M3 Switch, with its texts and its default.
@Composable
internal fun SettingsSwitchRow(
    @StringRes titleRes: Int,
    isChecked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    @StringRes summaryRes: Int? = null,
    default: Boolean = isChecked,
) {
    val isModified = isChecked != default

    TachiSettingRow(
        supportingContent = summaryRes?.let { summary -> { Text(text = stringResource(summary)) } },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isModified) {
                    TachiRestoreButton(
                        defaultLabel =
                            stringResource(if (default) UiR.string.ui_switch_on else UiR.string.ui_switch_off),
                        onRestore = { onChange(default) },
                    )
                }

                TachiSwitch(checked = isChecked)
            }
        },
        modifier =
            modifier
                .fillMaxWidth()
                .toggleable(value = isChecked, role = Role.Switch, onValueChange = onChange),
    ) {
        TachiSettingTitle(title = stringResource(titleRes), isModified = isModified)
    }
}

/** A row that opens a picker, with the current value as its summary. */
@Composable
internal fun SettingsValueRow(
    @StringRes titleRes: Int,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @StringRes summaryRes: Int? = null,
) {
    TachiSettingRow(
        supportingContent = {
            Column {
                summaryRes?.let { summary -> Text(text = stringResource(summary)) }

                Text(text = value, color = MaterialTheme.colorScheme.primary)
            }
        },
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(text = stringResource(titleRes))
    }
}

/** A pick among a few short [options], which sit on the card as a connected button group. */
@Suppress("UnstableCollections") // The labels are built once per change of the row's setting.
@Composable
internal fun SettingsButtonsRow(
    @StringRes titleRes: Int,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().tachiCard()) {
        // The options are the touch targets; the title over them is none.
        TachiSettingRow(minHeight = 0.dp) {
            Text(text = stringResource(titleRes))
        }

        TachiChoiceButtons(options = options, selected = selected, onSelect = onSelect)
    }
}

@Composable
internal fun SettingsInfoText(
    @StringRes textRes: Int,
) {
    TachiSettingInfo(text = stringResource(textRes))
}
