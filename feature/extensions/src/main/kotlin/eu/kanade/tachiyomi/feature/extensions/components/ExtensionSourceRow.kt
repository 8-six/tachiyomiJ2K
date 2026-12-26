package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionSourceInfo

/**
 * One source of the extension, as J2K lists them under the header: its name and language, the settings of a
 * configurable source, and the switch that shows or hides it in Browse.
 */
@Composable
internal fun ExtensionSourceRow(
    source: ExtensionSourceInfo,
    onToggle: (Boolean) -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]

    TachiListItem(
        modifier =
            modifier
                .toggleable(value = source.isEnabled, role = Role.Switch, onValueChange = onToggle),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        supportingContent = {
            Text(text = languageLabel(source.lang, locale))
        },
        trailingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(scaled(8.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (source.isConfigurable) {
                    TachiIconButton(
                        icon = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.extensions_source_settings, source.name),
                        onClick = onSettings,
                    )
                }

                // The row is the toggle, so the switch only shows the state.
                TachiSwitch(checked = source.isEnabled)
            }
        },
    ) {
        Text(
            text = source.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
