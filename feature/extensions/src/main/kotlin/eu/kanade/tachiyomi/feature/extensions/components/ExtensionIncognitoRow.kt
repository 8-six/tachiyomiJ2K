package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.ui.components.TachiSettingRow
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.feature.extensions.R

const val EXTENSION_INCOGNITO_TAG = "extension_incognito"

/** J2K's per-extension incognito switch: the glasses in the primary color, the title and what it pauses. */
@Composable
internal fun ExtensionIncognitoRow(
    isIncognito: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        TachiSettingRow(
            modifier =
                Modifier
                    .toggleable(value = isIncognito, role = Role.Switch, onValueChange = onToggle)
                    .testTag(EXTENSION_INCOGNITO_TAG),
            leadingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_incognito_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            supportingContent = {
                Text(text = stringResource(R.string.extensions_incognito_summary))
            },
            trailingContent = {
                // The row is the toggle, so the switch only shows the state.
                TachiSwitch(checked = isIncognito)
            },
        ) {
            Text(text = stringResource(R.string.extensions_incognito))
        }
    }
}
