package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.browse.R

const val SOURCE_MENU_PIN_TAG = "source_menu_pin"
const val SOURCE_MENU_SETTINGS_TAG = "source_menu_settings"

/** The long-press menu of a source row: pin or unpin, and the source's settings when it has some. */
@Composable
internal fun SourceRowMenu(
    isExpanded: Boolean,
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onPinClick: () -> Unit,
    onSettingsClick: (() -> Unit)?,
) {
    TachiDropdownMenu(expanded = isExpanded, onDismissRequest = onDismiss) {
        TachiMenuItem(
            text = { Text(stringResource(if (isPinned) R.string.browse_unpin else R.string.browse_pin)) },
            onClick = {
                onDismiss()
                onPinClick()
            },
            modifier = Modifier.testTag(SOURCE_MENU_PIN_TAG),
        )

        if (onSettingsClick != null) {
            TachiMenuItem(
                text = { Text(stringResource(R.string.browse_settings)) },
                onClick = {
                    onDismiss()
                    onSettingsClick()
                },
                modifier = Modifier.testTag(SOURCE_MENU_SETTINGS_TAG),
            )
        }
    }
}
