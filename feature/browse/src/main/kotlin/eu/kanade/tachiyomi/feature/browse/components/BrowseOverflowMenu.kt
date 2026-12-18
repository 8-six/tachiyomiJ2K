package eu.kanade.tachiyomi.feature.browse.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.browse.R

const val BROWSE_MORE_TAG = "browse_more_action"
const val BROWSE_GROUPING_TAG = "browse_grouping_action"
const val BROWSE_LOCAL_FOLDERS_TAG = "browse_local_folders_action"
const val BROWSE_EXTENSIONS_TAG = "browse_extensions_action"
const val BROWSE_MIGRATION_TAG = "browse_migration_action"

/**
 * The overflow at the end of the search pill: grouping, extensions, migration and local folders, then the app's
 * [overflowItems] (J2K's incognito, Settings, Statistics, About and Help), as J2K's Browse ⋮ opens the same main
 * menu as Library and Recents. J2K's Browse sheet keeps extensions and migration as two tabs side by side, so they
 * stay next to each other here.
 */
@Suppress("LongParameterList") // One callback per menu entry.
@Composable
internal fun BrowseOverflowMenu(
    isGroupedByRepository: Boolean,
    onGroupingClick: () -> Unit,
    onLocalFoldersClick: (() -> Unit)?,
    onExtensionsClick: (() -> Unit)? = null,
    onMigrationClick: (() -> Unit)? = null,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val close = { isExpanded = false }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.browse_more_options),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(BROWSE_MORE_TAG),
        )

        TachiDropdownMenu(isExpanded = isExpanded, onDismiss = { isExpanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.browse_group_by_repository)) },
                trailingIcon =
                    if (isGroupedByRepository) {
                        { Icon(imageVector = Icons.Default.Check, contentDescription = null) }
                    } else {
                        null
                    },
                onClick = {
                    isExpanded = false
                    onGroupingClick()
                },
                modifier = Modifier.testTag(BROWSE_GROUPING_TAG),
            )

            if (onExtensionsClick != null) {
                ClosingMenuItem(
                    label = R.string.browse_extensions,
                    tag = BROWSE_EXTENSIONS_TAG,
                    onClick = onExtensionsClick,
                    onClose = close,
                )
            }

            if (onMigrationClick != null) {
                ClosingMenuItem(
                    label = R.string.browse_migration,
                    tag = BROWSE_MIGRATION_TAG,
                    onClick = onMigrationClick,
                    onClose = close,
                )
            }

            if (onLocalFoldersClick != null) {
                ClosingMenuItem(
                    label = R.string.browse_local_folders,
                    tag = BROWSE_LOCAL_FOLDERS_TAG,
                    onClick = onLocalFoldersClick,
                    onClose = close,
                )
            }

            overflowItems?.invoke(close)
        }
    }
}

// The menu closes before the entry acts, so a screen it opens does not come back to an open menu.
@Composable
private fun ClosingMenuItem(
    @StringRes label: Int,
    tag: String,
    onClick: () -> Unit,
    onClose: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        onClick = {
            onClose()
            onClick()
        },
        modifier = Modifier.testTag(tag),
    )
}
