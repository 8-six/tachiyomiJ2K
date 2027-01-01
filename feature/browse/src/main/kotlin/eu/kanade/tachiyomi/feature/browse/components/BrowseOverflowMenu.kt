package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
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
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.TachiMenuCheck
import eu.kanade.tachiyomi.core.ui.components.TachiMenuChoice
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPageItem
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
 * The ⋮ of Browse: J2K's All, Manga and Novel once both kinds are listed, how the sources are shown, the local folders
 * and then the app's [overflowItems], the same as in every other tab.
 */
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
            val pick = { action: () -> Unit ->
                isExpanded = false
                action()
            }

            if (state.isShowingContentTypeFilter) {
                SourceContentType.entries.forEach { type ->
                    TachiMenuChoice(
                        label = stringResource(type.labelRes()),
                        isSelected = type == state.contentType,
                        onClick = { pick { onEvent(BrowseEvent.ContentTypeSelected(type)) } },
                    )
                }

                TachiMenuDivider()
            }

            SourceListItems(
                isGrouped = state.isGroupedByRepository,
                onGroupingToggle = { onEvent(BrowseEvent.GroupingToggled) },
                onCategories = { pick { onEvent(BrowseEvent.Category(SourceCategoryEvent.PickerOpened)) } },
            )

            if (onLocalFoldersClick != null) {
                TachiMenuAction(
                    label = stringResource(R.string.browse_local_folders),
                    icon = painterResource(R.drawable.ic_folder_24dp),
                    onClick = { pick(onLocalFoldersClick) },
                    modifier = Modifier.testTag(BROWSE_LOCAL_FOLDERS_TAG),
                )
            }

            if (overflowItems != null) {
                TachiMenuDivider()
                overflowItems(close)
            }
        }
    }
}

// How the list of sources is laid out, and the sources it keeps.
@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // The column of the menu holds them.
@Composable
private fun SourceListItems(
    isGrouped: Boolean,
    onGroupingToggle: () -> Unit,
    onCategories: () -> Unit,
) {
    TachiMenuCheck(
        label = stringResource(R.string.browse_group_by_repository),
        isChecked = isGrouped,
        icon = painterResource(R.drawable.ic_view_list_24dp),
        onChange = { onGroupingToggle() },
        modifier = Modifier.testTag(BROWSE_GROUPING_TAG),
    )
    TachiMenuPageItem(
        title = stringResource(R.string.source_categories),
        leadingIcon = { Icon(painterResource(R.drawable.ic_rule_24dp), contentDescription = null) },
        onClick = onCategories,
        modifier = Modifier.testTag(BROWSE_CATEGORY_TAG),
    )
}
