package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.feature.extensions.R

const val EXTENSION_INCOGNITO_TAG = "extension_incognito"

private val TextRoom = 4.dp

/** J2K's per-extension incognito switch: the glasses in the primary color, the title and what it pauses. */
@Composable
internal fun ExtensionIncognitoRow(
    isIncognito: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(scaled(16.dp)),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                .toggleable(value = isIncognito, role = Role.Switch, onValueChange = onToggle)
                .testTag(EXTENSION_INCOGNITO_TAG)
                .padding(horizontal = TachiTokens.ListHorizontalMargin),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_incognito_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )

        Column(modifier = Modifier.weight(1f).padding(vertical = LocalTachiSpacing.current.scaled(TextRoom))) {
            Text(text = stringResource(R.string.extensions_incognito), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(R.string.extensions_incognito_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // The row is the toggle, so the switch only shows the state.
        TachiSwitch(checked = isIncognito)
    }
}
