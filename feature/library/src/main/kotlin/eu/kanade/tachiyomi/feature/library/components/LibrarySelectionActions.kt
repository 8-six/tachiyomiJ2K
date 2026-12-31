package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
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

/** How many works are picked, over the page while there are some, and the ways to pick more. */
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
        picks = { SelectionPicks(onEvent = onEvent) },
    )
}

@Composable
private fun SelectionPicks(onEvent: (LibraryEvent) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    val pick = { event: LibraryEvent ->
        isOpen = false
        onEvent(event)
    }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(UiR.string.ui_more_options),
            onClick = { isOpen = true },
        )
        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            LibraryMenuItem(
                label = stringResource(R.string.library_category_all),
                icon = UiR.drawable.ic_select_all_24dp,
                onClick = { pick(LibraryEvent.AllSelected) },
            )
            LibraryMenuItem(
                label = stringResource(R.string.library_select_invert),
                icon = UiR.drawable.ic_flip_to_back_24dp,
                onClick = { pick(LibraryEvent.SelectionInverted) },
            )
            LibraryMenuItem(
                label = stringResource(R.string.library_select_unread),
                icon = R.drawable.ic_eye_off_outline_24dp,
                onClick = { pick(LibraryEvent.UnreadSelected) },
            )
            LibraryMenuItem(
                label = stringResource(R.string.library_title_novels),
                icon = UiR.drawable.ic_book_24dp,
                onClick = { pick(LibraryEvent.NovelsSelected) },
            )
        }
    }
}

/** The actions on the picked works, with the less used ones under "More". */
@Composable
internal fun LibrarySelectionActions(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isMoving by rememberSaveable { mutableStateOf(false) }
    var isRemoving by rememberSaveable { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }

    TachiSelectionActions(
        actions =
            listOf(
                ConnectedAction(
                    icon = painterResource(R.drawable.ic_file_download_24dp),
                    label = stringResource(UiR.string.ui_download),
                    onClick = { isDownloading = true },
                ),
                ConnectedAction(
                    icon = painterResource(R.drawable.ic_label_24dp),
                    label = stringResource(R.string.library_categories),
                    description = stringResource(R.string.library_move_to_categories),
                    onClick = { isMoving = true },
                ),
                ConnectedAction(
                    icon = painterResource(R.drawable.ic_delete_24dp),
                    label = stringResource(UiR.string.ui_remove),
                    onClick = { isRemoving = true },
                ),
            ),
        modifier = modifier,
        firstMenu = {
            TachiDropdownMenu(expanded = isDownloading, onDismissRequest = { isDownloading = false }) {
                LibraryDownloadItems { amount ->
                    isDownloading = false
                    onEvent(LibraryEvent.SelectionDownloaded(amount))
                }
            }
        },
    ) { isOpen, onDismiss ->
        LibrarySelectionMenu(state = state, isOpen = isOpen, onDismiss = onDismiss, onEvent = onEvent)
    }

    if (isMoving) {
        LibraryCategorySheet(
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

// Migrate needs a work from an online source.
@Composable
private fun LibrarySelectionMenu(
    state: LibraryUiState,
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onEvent: (LibraryEvent) -> Unit,
) {
    val migrationKeys = state.migrationKeys
    val count = state.selectedKeys.size
    val pick = { event: LibraryEvent ->
        onDismiss()
        onEvent(event)
    }

    TachiDropdownMenu(expanded = isOpen, onDismissRequest = onDismiss) {
        LibraryMenuItem(
            label = pluralStringResource(id = R.plurals.library_mark_as_read, count = count),
            icon = R.drawable.ic_done_all_24dp,
            onClick = { pick(LibraryEvent.SelectionMarkedRead(isRead = true)) },
        )
        LibraryMenuItem(
            label = pluralStringResource(id = R.plurals.library_mark_as_unread, count = count),
            icon = R.drawable.ic_eye_off_outline_24dp,
            onClick = { pick(LibraryEvent.SelectionMarkedRead(isRead = false)) },
        )

        if (state.isBulkEditable || migrationKeys.isNotEmpty() || state.isShareable) TachiMenuDivider()

        if (state.isBulkEditable) {
            LibraryMenuItem(
                label = stringResource(UiR.string.ui_edit),
                icon = R.drawable.ic_edit_24dp,
                onClick = { pick(LibraryEvent.SelectionEditClicked) },
            )
        }

        if (migrationKeys.isNotEmpty()) {
            LibraryMenuItem(
                label = stringResource(R.string.library_migrate),
                icon = R.drawable.ic_swap_horiz_24dp,
                onClick = { pick(LibraryEvent.MigrateClicked(migrationKeys)) },
            )
        }

        if (state.isShareable) {
            LibraryMenuItem(
                label = stringResource(UiR.string.ui_share),
                icon = R.drawable.ic_share_24dp,
                onClick = { pick(LibraryEvent.SelectionShared) },
            )
        }
    }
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
