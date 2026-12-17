package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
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
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.browse.R

const val BROWSE_MORE_TAG = "browse_more_action"
const val BROWSE_GROUPING_TAG = "browse_grouping_action"
const val BROWSE_LOCAL_FOLDERS_TAG = "browse_local_folders_action"
const val BROWSE_EXTENSIONS_TAG = "browse_extensions_action"
const val BROWSE_SETTINGS_TAG = "browse_settings_action"

/** The overflow at the end of the search pill: grouping, extensions, local folders and settings. */
@Composable
internal fun BrowseOverflowMenu(
    isGroupedByRepository: Boolean,
    onGroupingClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLocalFoldersClick: (() -> Unit)?,
    onExtensionsClick: (() -> Unit)? = null,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.browse_more_options),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(BROWSE_MORE_TAG),
        )

        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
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
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.browse_extensions)) },
                    onClick = {
                        isExpanded = false
                        onExtensionsClick()
                    },
                    modifier = Modifier.testTag(BROWSE_EXTENSIONS_TAG),
                )
            }

            if (onLocalFoldersClick != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.browse_local_folders)) },
                    onClick = {
                        isExpanded = false
                        onLocalFoldersClick()
                    },
                    modifier = Modifier.testTag(BROWSE_LOCAL_FOLDERS_TAG),
                )
            }

            DropdownMenuItem(
                text = { Text(stringResource(R.string.browse_settings)) },
                onClick = {
                    isExpanded = false
                    onSettingsClick()
                },
                modifier = Modifier.testTag(BROWSE_SETTINGS_TAG),
            )
        }
    }
}
