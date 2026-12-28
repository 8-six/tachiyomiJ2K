package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.core.ui.R as UiR

const val EXTENSIONS_MORE_TAG = "extensions_more"
const val EXTENSIONS_REFRESH_TAG = "extensions_refresh"
const val EXTENSIONS_MIGRATION_TAG = "extensions_migration"
const val EXTENSIONS_SETTINGS_TAG = "extensions_settings"

/** The ⋮ of the Extensions tab: its own entries, then the app's [overflowItems]. */
@Suppress("LongParameterList") // One callback per menu entry.
@Composable
internal fun ExtensionsOverflowMenu(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onMigrationClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    // The menu closes before the entry acts, so a screen it opens does not come back to an open menu.
    val pick = { action: () -> Unit ->
        isExpanded = false
        action()
    }

    Box(modifier = modifier) {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(UiR.string.ui_more_options),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(EXTENSIONS_MORE_TAG),
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            TachiMenuItem(
                text = { Text(text = stringResource(R.string.extensions_refresh)) },
                leadingIcon = { Icon(imageVector = Icons.Default.Refresh, contentDescription = null) },
                enabled = !isRefreshing,
                onClick = { pick(onRefresh) },
                modifier = Modifier.testTag(EXTENSIONS_REFRESH_TAG),
            )
            TachiMenuItem(
                text = { Text(text = stringResource(R.string.extensions_migrate_works)) },
                leadingIcon = {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_swap_horiz_24dp),
                        contentDescription = null,
                    )
                },
                onClick = { pick(onMigrationClick) },
                modifier = Modifier.testTag(EXTENSIONS_MIGRATION_TAG),
            )
            TachiMenuItem(
                text = { Text(text = stringResource(R.string.extensions_settings)) },
                leadingIcon = { Icon(imageVector = Icons.Default.Settings, contentDescription = null) },
                onClick = { pick(onSettingsClick) },
                modifier = Modifier.testTag(EXTENSIONS_SETTINGS_TAG),
            )
            overflowItems?.invoke { isExpanded = false }
        }
    }
}
