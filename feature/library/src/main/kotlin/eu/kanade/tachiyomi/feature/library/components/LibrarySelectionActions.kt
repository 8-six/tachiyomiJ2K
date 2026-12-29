package eu.kanade.tachiyomi.feature.library.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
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
import eu.kanade.tachiyomi.core.ui.components.ConnectedAction
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionActions
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionCount
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionTopBar
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryCovers
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.categoryPicks
import eu.kanade.tachiyomi.feature.library.state.isBulkEditable
import eu.kanade.tachiyomi.feature.library.state.isShareable
import eu.kanade.tachiyomi.feature.library.state.migrationKeys
import eu.kanade.tachiyomi.core.ui.R as UiR

/** How many works are picked, over the page while there are some. */
@Composable
internal fun LibrarySelectionTopBar(
    count: Int,
    onEvent: (LibraryEvent) -> Unit,
) {
    TachiSelectionTopBar(
        title = {
            TachiSelectionCount(
                count = count,
                label = { picked ->
                    pluralStringResource(id = R.plurals.library_selected_count, count = picked, picked)
                },
            )
        },
        onClose = { onEvent(LibraryEvent.SelectionCleared) },
        onSelectAll = { onEvent(LibraryEvent.AllSelected) },
        onInvert = { onEvent(LibraryEvent.SelectionInverted) },
    )
}

/** The actions on the picked works, with the less used ones under "More". Migrate needs one from an online source. */
@Composable
internal fun LibrarySelectionActions(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isMoving by rememberSaveable { mutableStateOf(false) }
    var isRemoving by rememberSaveable { mutableStateOf(false) }
    val migrationKeys = state.migrationKeys

    TachiSelectionActions(
        actions =
            listOfNotNull(
                ConnectedAction(
                    icon = painterResource(R.drawable.ic_label_24dp),
                    label = stringResource(R.string.library_categories),
                    description = stringResource(R.string.library_move_to_categories),
                    onClick = { isMoving = true },
                ),
                ConnectedAction(
                    icon = painterResource(R.drawable.ic_swap_horiz_24dp),
                    label = stringResource(R.string.library_migrate),
                    onClick = { onEvent(LibraryEvent.MigrateClicked(migrationKeys)) },
                ).takeIf { migrationKeys.isNotEmpty() },
                ConnectedAction(
                    icon = painterResource(R.drawable.ic_delete_24dp),
                    label = stringResource(UiR.string.ui_remove),
                    onClick = { isRemoving = true },
                ),
            ),
        modifier = modifier,
    ) { isOpen, onDismiss ->
        LibrarySelectionMenu(state = state, isOpen = isOpen, onDismiss = onDismiss, onEvent = onEvent)
    }

    if (isMoving) {
        LibraryMoveToCategoriesDialog(
            picks = { state.categoryPicks() },
            onEvent = onEvent,
            onDismiss = { isMoving = false },
        )
    }

    if (isRemoving) {
        LibraryRemoveDialog(
            count = state.selectedKeys.size,
            onConfirm = { isFromLibrary ->
                isRemoving = false
                onEvent(LibraryEvent.SelectionRemoved(isFromLibrary = isFromLibrary))
            },
            onDismiss = { isRemoving = false },
        )
    }
}

@Composable
private fun LibrarySelectionMenu(
    state: LibraryUiState,
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onEvent: (LibraryEvent) -> Unit,
) {
    // The read mark waiting for J2K's confirmation: true for read, false for unread, null for none.
    var isMarkingRead by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val pick = { event: LibraryEvent ->
        onDismiss()
        onEvent(event)
    }

    TachiDropdownMenu(expanded = isOpen, onDismissRequest = onDismiss) {
        if (state.isBulkEditable) {
            SelectionMenuItem(label = UiR.string.ui_edit, icon = R.drawable.ic_edit_24dp) {
                pick(LibraryEvent.SelectionEditClicked)
            }
        }

        SelectionMenuItem(label = R.string.library_download_unread, icon = R.drawable.ic_file_download_24dp) {
            pick(LibraryEvent.SelectionDownloaded)
        }

        SelectionMenuItem(label = R.string.library_mark_as_read, icon = R.drawable.ic_done_all_24dp) {
            onDismiss()
            isMarkingRead = true
        }

        SelectionMenuItem(label = R.string.library_mark_as_unread, icon = R.drawable.ic_eye_off_outline_24dp) {
            onDismiss()
            isMarkingRead = false
        }

        if (state.isShareable) {
            SelectionMenuItem(label = UiR.string.ui_share, icon = R.drawable.ic_share_24dp) {
                pick(LibraryEvent.SelectionShared)
            }
        }
    }

    isMarkingRead?.let { isRead ->
        LibraryMarkReadDialog(
            isRead = isRead,
            covers = state.selectedCovers(),
            count = state.selectedKeys.size,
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

@Preview(widthDp = 360)
@Composable
private fun LibrarySelectionPreview() {
    TachiTheme(dynamicColor = false) {
        Column {
            LibrarySelectionTopBar(count = 3, onEvent = {})
            LibrarySelectionActions(state = LibraryUiState(), onEvent = {})
        }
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
