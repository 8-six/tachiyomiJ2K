package eu.kanade.tachiyomi.feature.tracking.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.ui.components.TachiGroupTitle
import eu.kanade.tachiyomi.core.ui.components.TachiSettingInfo
import eu.kanade.tachiyomi.core.ui.components.TachiSettingRow
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch

/** A settings category title, as J2K's preference categories. */
@Composable
internal fun SettingsCategory(
    @StringRes titleRes: Int,
) {
    TachiGroupTitle(title = stringResource(titleRes))
}

@Composable
internal fun SettingsSwitchRow(
    @StringRes titleRes: Int,
    isChecked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    @StringRes summaryRes: Int? = null,
) {
    TachiSettingRow(
        supportingContent = summaryRes?.let { summary -> { Text(text = stringResource(summary)) } },
        trailingContent = { TachiSwitch(checked = isChecked) },
        modifier =
            modifier
                .fillMaxWidth()
                .toggleable(value = isChecked, role = Role.Switch, onValueChange = onChange),
    ) {
        Text(text = stringResource(titleRes))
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

@Composable
internal fun SettingsInfoText(
    @StringRes textRes: Int,
) {
    TachiSettingInfo(text = stringResource(textRes))
}
