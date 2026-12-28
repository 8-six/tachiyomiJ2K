package eu.kanade.tachiyomi.feature.browse.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiRadioButton
import eu.kanade.tachiyomi.domain.browse.SourceContentType
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.BrowseEvent
import eu.kanade.tachiyomi.feature.browse.state.BrowseUiState
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

const val BROWSE_MORE_TAG = "browse_more_action"
const val BROWSE_GROUPING_TAG = "browse_grouping_action"
const val BROWSE_CATEGORY_TAG = "browse_category_action"
const val BROWSE_LOCAL_FOLDERS_TAG = "browse_local_folders_action"

/**
 * The ⋮ of Browse: J2K's All, Manga and Novel once both kinds are listed, grouping, its source category and local
 * folders, then the app's [overflowItems] (J2K's incognito, Settings, Statistics, About and Help), as J2K's Browse ⋮
 * opens the same main menu as Library and Recents.
 */
@Suppress("LongMethod") // One flat entry after another.
@Composable
internal fun BrowseOverflowMenu(
    state: BrowseUiState,
    onEvent: (BrowseEvent) -> Unit,
    onLocalFoldersClick: (() -> Unit)?,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val close = { isExpanded = false }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(UiR.string.ui_more_options),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(BROWSE_MORE_TAG),
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = close) {
            if (state.isShowingContentTypeFilter) {
                ContentTypeItems(
                    selected = state.contentType,
                    onSelect = { type ->
                        isExpanded = false
                        onEvent(BrowseEvent.ContentTypeSelected(type))
                    },
                )
                TachiDivider()
            }

            TachiMenuItem(
                text = { Text(stringResource(R.string.browse_group_by_repository)) },
                leadingIcon = { MenuIcon(R.drawable.ic_view_list_24dp) },
                trailingIcon =
                    if (state.isGroupedByRepository) {
                        { Icon(imageVector = Icons.Default.Check, contentDescription = null) }
                    } else {
                        null
                    },
                onClick = {
                    isExpanded = false
                    onEvent(BrowseEvent.GroupingToggled)
                },
                modifier = Modifier.testTag(BROWSE_GROUPING_TAG),
            )
            TachiMenuItem(
                text = { Text(stringResource(R.string.source_categories)) },
                leadingIcon = { MenuIcon(R.drawable.ic_rule_24dp) },
                trailingIcon =
                    if (state.category.active.isNotEmpty()) {
                        { Icon(imageVector = Icons.Default.Check, contentDescription = null) }
                    } else {
                        null
                    },
                onClick = {
                    isExpanded = false
                    onEvent(BrowseEvent.Category(SourceCategoryEvent.PickerOpened))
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

@Composable
private fun ContentTypeItems(
    selected: SourceContentType,
    onSelect: (SourceContentType) -> Unit,
) {
    SourceContentType.entries.forEach { type ->
        val isSelected = type == selected

        TachiMenuItem(
            text = { Text(text = stringResource(type.labelRes())) },
            leadingIcon = { TachiRadioButton(selected = isSelected) },
            onClick = { onSelect(type) },
            modifier =
                Modifier.semantics {
                    role = Role.RadioButton
                    this.selected = isSelected
                },
        )
    }
}

// The main menu's entries below have icons, so these have them too and the texts line up.
@Composable
internal fun MenuIcon(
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
    TachiMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = { MenuIcon(icon) },
        onClick = {
            onClose()
            onClick()
        },
        modifier = Modifier.testTag(tag),
    )
}
