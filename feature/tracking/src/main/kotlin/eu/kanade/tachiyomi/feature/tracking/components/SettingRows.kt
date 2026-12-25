package eu.kanade.tachiyomi.feature.tracking.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TACHI_GROUP_BREAK
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors

/** A settings category title, as J2K's preference categories. */
@Composable
internal fun SettingsCategory(
    @StringRes titleRes: Int,
) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            Modifier
                .layoutId(TACHI_GROUP_BREAK)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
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
    TachiListItem(
        colors = tachiItemColors(),
        supportingContent = summaryRes?.let { summary -> { SettingSummary(text = stringResource(summary)) } },
        trailingContent = { TachiSwitch(checked = isChecked) },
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
    TachiListItem(
        colors = tachiItemColors(),
        supportingContent = { SettingSummary(text = value) },
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(text = stringResource(titleRes))
    }
}

// The size of the summaries on the app's other settings pages.
@Composable
private fun SettingSummary(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium)
}

@Composable
internal fun SettingsInfoText(
    @StringRes textRes: Int,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.tachiCard().fillMaxWidth().padding(16.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
