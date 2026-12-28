package eu.kanade.tachiyomi.feature.library.components

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionBar
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryCovers
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.categoryPicks
import eu.kanade.tachiyomi.feature.library.state.isBulkEditable
import eu.kanade.tachiyomi.feature.library.state.isShareable
import eu.kanade.tachiyomi.feature.library.state.migrationKeys
import eu.kanade.tachiyomi.core.ui.R as UiR

/**
 * J2K's selection mode in the search card's place: close, the count, then the bulk [actions] and
 * the overflow with select all, invert and the read marks. Back ends the selection, as the close
 * button does.
 */
@Suppress("LongParameterList") // The count, covers and menu items describe the picks; the rest is the slot.
@Composable
internal fun LibrarySelectionBar(
    count: Int,
    covers: LibraryCovers,
    onEvent: (LibraryEvent) -> Unit,
    modifier: Modifier = Modifier,
    menu: LibrarySelectionMenuItems = LibrarySelectionMenuItems(),
    actions: @Composable RowScope.() -> Unit = {},
) {
    BackHandler { onEvent(LibraryEvent.SelectionCleared) }

    TachiSelectionBar(
        count = count,
        label = { picked -> pluralStringResource(id = R.plurals.library_selected_count, count = picked, picked) },
        closeDescription = stringResource(R.string.library_selection_close),
        onClose = { onEvent(LibraryEvent.SelectionCleared) },
        modifier = modifier,
    ) {
        actions()
        LibrarySelectionMenu(count = count, covers = covers, items = menu, onEvent = onEvent)
    }
}

@Composable
private fun LibrarySelectionMenu(
    count: Int,
    covers: LibraryCovers,
    items: LibrarySelectionMenuItems,
    onEvent: (LibraryEvent) -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    // The read mark waiting for J2K's confirmation: true for read, false for unread, null for none.
    var isMarkingRead by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val pick = { event: LibraryEvent ->
        isExpanded = false
        onEvent(event)
    }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.library_selection_more),
            onClick = { isExpanded = true },
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            SelectionMenuItem(label = UiR.string.ui_select_all, icon = R.drawable.ic_select_all_24dp) {
                pick(LibraryEvent.AllSelected)
            }

            SelectionMenuItem(label = R.string.library_select_inverse, icon = R.drawable.ic_flip_to_back_24dp) {
                pick(LibraryEvent.SelectionInverted)
            }

            if (items.isEditShown) {
                SelectionMenuItem(label = UiR.string.ui_edit, icon = R.drawable.ic_edit_24dp) {
                    pick(LibraryEvent.SelectionEditClicked)
                }
            }

            SelectionMenuItem(label = R.string.library_download_unread, icon = R.drawable.ic_file_download_24dp) {
                pick(LibraryEvent.SelectionDownloaded)
            }

            SelectionMenuItem(label = R.string.library_mark_as_read, icon = R.drawable.ic_done_all_24dp) {
                isExpanded = false
                isMarkingRead = true
            }

            SelectionMenuItem(label = R.string.library_mark_as_unread, icon = R.drawable.ic_eye_off_outline_24dp) {
                isExpanded = false
                isMarkingRead = false
            }

            if (items.isShareShown) {
                SelectionMenuItem(label = UiR.string.ui_share, icon = R.drawable.ic_share_24dp) {
                    pick(LibraryEvent.SelectionShared)
                }
            }
        }
    }

    isMarkingRead?.let { isRead ->
        LibraryMarkReadDialog(
            isRead = isRead,
            covers = covers,
            count = count,
            onConfirm = {
                isMarkingRead = null
                onEvent(LibraryEvent.SelectionMarkedRead(isRead = isRead))
            },
            onDismiss = { isMarkingRead = null },
        )
    }
}

@Composable
private fun SelectionMenuItem(
    @StringRes label: Int,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = { Icon(painter = painterResource(icon), contentDescription = null) },
        onClick = onClick,
    )
}

// J2K's selection mode replaces the search card while entries are picked.
internal fun LibraryUiState.librarySelectionBar(onEvent: (LibraryEvent) -> Unit): (@Composable (Modifier) -> Unit)? =
    if (isSelecting) {
        { barModifier ->
            LibrarySelectionBar(
                count = selectedKeys.size,
                covers = selectedCovers(),
                onEvent = onEvent,
                modifier = barModifier,
                menu = LibrarySelectionMenuItems(isEditShown = isBulkEditable, isShareShown = isShareable),
            ) {
                LibraryMoveToCategoriesAction(picks = { categoryPicks() }, onEvent = onEvent)
                LibraryRemoveAction(count = selectedKeys.size, onEvent = onEvent)
                migrationKeys.takeIf { keys -> keys.isNotEmpty() }?.let { keys ->
                    LibraryMigrateAction(onClick = { onEvent(LibraryEvent.MigrateClicked(keys)) })
                }
            }
        }
    } else {
        null
    }

@Preview(widthDp = 360)
@Composable
private fun LibrarySelectionBarPreview() {
    TachiTheme(dynamicColor = false) {
        LibrarySelectionBar(count = 3, covers = LibraryCovers(), onEvent = {})
    }
}

// The picked entries in library order, once each, for the cover stacks of the selection dialogs.
internal fun LibraryUiState.selectedCovers(): LibraryCovers =
    LibraryCovers(
        sections
            .asSequence()
            .flatMap { section -> section.entries }
            .filter { entry -> entry.key in selectedKeys }
            .distinctBy { entry -> entry.key }
            .toList(),
    )
