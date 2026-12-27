package eu.kanade.tachiyomi.feature.browse.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.browse.R

const val SOURCE_MENU_LATEST_TAG = "source_menu_latest"
const val SOURCE_MENU_PIN_TAG = "source_menu_pin"
const val SOURCE_MENU_HIDE_TAG = "source_menu_hide"
const val SOURCE_MENU_SETTINGS_TAG = "source_menu_settings"

/**
 * The long-press menu of a source. [onLatestClick] is null when the source has no latest works or the row opens them
 * already, and [onSettingsClick] when it has no settings.
 */
@Suppress("LongParameterList") // One callback per menu entry.
@Composable
internal fun SourceRowMenu(
    isExpanded: Boolean,
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onLatestClick: (() -> Unit)?,
    onPinClick: () -> Unit,
    onHideClick: () -> Unit,
    onSettingsClick: (() -> Unit)?,
) {
    // The menu closes before the entry acts, so a screen it opens does not come back to an open menu.
    val pick = { action: () -> Unit ->
        onDismiss()
        action()
    }

    TachiDropdownMenu(expanded = isExpanded, onDismissRequest = onDismiss) {
        if (onLatestClick != null) {
            SourceMenuItem(
                label = R.string.browse_latest,
                icon = painterResource(R.drawable.ic_schedule_24dp),
                tag = SOURCE_MENU_LATEST_TAG,
                onClick = { pick(onLatestClick) },
            )
        }

        SourceMenuItem(
            label = if (isPinned) R.string.browse_unpin else R.string.browse_pin,
            icon = painterResource(if (isPinned) R.drawable.ic_pin_24dp else R.drawable.ic_pin_outline_24dp),
            tag = SOURCE_MENU_PIN_TAG,
            onClick = { pick(onPinClick) },
        )
        SourceMenuItem(
            label = R.string.browse_hide,
            icon = painterResource(R.drawable.ic_visibility_off_24dp),
            tag = SOURCE_MENU_HIDE_TAG,
            onClick = { pick(onHideClick) },
        )

        if (onSettingsClick != null) {
            SourceMenuItem(
                label = R.string.browse_settings,
                icon = rememberVectorPainter(Icons.Default.Settings),
                tag = SOURCE_MENU_SETTINGS_TAG,
                onClick = { pick(onSettingsClick) },
            )
        }
    }
}

@Composable
private fun SourceMenuItem(
    @StringRes label: Int,
    icon: Painter,
    tag: String,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(text = stringResource(label)) },
        leadingIcon = { Icon(painter = icon, contentDescription = null) },
        onClick = onClick,
        modifier = Modifier.testTag(tag),
    )
}
