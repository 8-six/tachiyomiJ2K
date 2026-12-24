package eu.kanade.tachiyomi.feature.browse.components

import androidx.annotation.DrawableRes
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.browse.R

const val BROWSE_MORE_TAG = "browse_more_action"
const val BROWSE_GROUPING_TAG = "browse_grouping_action"
const val BROWSE_CATEGORY_TAG = "browse_category_action"
const val BROWSE_LOCAL_FOLDERS_TAG = "browse_local_folders_action"

/**
 * The overflow at the end of the search pill: grouping, J2K's source category and local folders, then the app's
 * [overflowItems] (J2K's incognito, Settings, Statistics, About and Help), as J2K's Browse ⋮ opens the same main
 * menu as Library and Recents. Extensions, repositories and migration are the tabs of the Browse sheet.
 */
@Suppress("LongParameterList") // One callback per menu entry.
@Composable
internal fun BrowseOverflowMenu(
    isGroupedByRepository: Boolean,
    isCategoryActive: Boolean,
    onGroupingClick: () -> Unit,
    onCategoryClick: () -> Unit,
    onLocalFoldersClick: (() -> Unit)?,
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

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.browse_group_by_repository)) },
                leadingIcon = { MenuIcon(R.drawable.ic_view_list_24dp) },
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

            DropdownMenuItem(
                text = { Text(stringResource(R.string.source_categories)) },
                leadingIcon = { MenuIcon(R.drawable.ic_label_outline_24dp) },
                trailingIcon =
                    if (isCategoryActive) {
                        { Icon(imageVector = Icons.Default.Check, contentDescription = null) }
                    } else {
                        null
                    },
                onClick = {
                    isExpanded = false
                    onCategoryClick()
                },
                modifier = Modifier.testTag(BROWSE_CATEGORY_TAG),
            )

            if (onLocalFoldersClick != null) {
                ClosingMenuItem(
                    label = R.string.browse_local_folders,
                    icon = R.drawable.ic_folder_24dp,
                    tag = BROWSE_LOCAL_FOLDERS_TAG,
                    onClick = onLocalFoldersClick,
                    onClose = close,
                )
            }

            overflowItems?.invoke(close)
        }
    }
}

// The main menu's entries below have icons, so these have them too and the texts line up.
@Composable
private fun MenuIcon(
    @DrawableRes icon: Int,
) {
    Icon(painter = painterResource(icon), contentDescription = null)
}

// The menu closes before the entry acts, so a screen it opens does not come back to an open menu.
@Composable
private fun ClosingMenuItem(
    @StringRes label: Int,
    @DrawableRes icon: Int,
    tag: String,
    onClick: () -> Unit,
    onClose: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = { MenuIcon(icon) },
        onClick = {
            onClose()
            onClick()
        },
        modifier = Modifier.testTag(tag),
    )
}
