package eu.kanade.tachiyomi.feature.tracking.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

/** A settings category title, as J2K's preference categories. */
@Composable
internal fun SettingsCategory(
    @StringRes titleRes: Int,
) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
internal fun SettingsSwitchRow(
    @StringRes titleRes: Int,
    isChecked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    @StringRes summaryRes: Int? = null,
) {
    ListItem(
        supportingContent = summaryRes?.let { summary -> { Text(text = stringResource(summary)) } },
        trailingContent = { Switch(checked = isChecked, onCheckedChange = null) },
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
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
) {
    ListItem(
        supportingContent = { Text(text = value) },
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(text = stringResource(titleRes))
    }
}

@Composable
internal fun SettingsInfoText(
    @StringRes textRes: Int,
) {
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
