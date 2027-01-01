package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.ConnectedAction
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionActions
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionCount
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionPicks
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionTopBar
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryCovers
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryPickStatus
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.categoryPicks
import eu.kanade.tachiyomi.feature.library.state.isBulkEditable
import eu.kanade.tachiyomi.feature.library.state.isShareable
import eu.kanade.tachiyomi.feature.library.state.migrationKeys
import eu.kanade.tachiyomi.feature.library.state.pickStatus
import eu.kanade.tachiyomi.core.ui.R as UiR

/** How many works are picked, over a page with a toolbar, and the ways to pick more. */
@Composable
internal fun LibrarySelectionTopBar(
    count: Int,
    onEvent: (LibraryEvent) -> Unit,
) {
    TachiSelectionTopBar(
        title = { SelectedCount(count = count) },
        onClose = { onEvent(LibraryEvent.SelectionCleared) },
        onSelectAll = { onEvent(LibraryEvent.AllSelected) },
        onInvert = { onEvent(LibraryEvent.SelectionInverted) },
    )
}

/** [LibrarySelectionTopBar] inside the search card: each button stands where the search has its own. */
@Composable
internal fun LibrarySelectionRow(
    count: Int,
    onEvent: (LibraryEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(TachiTokens.TouchTarget), contentAlignment = Alignment.Center) {
            TachiIconButton(
                icon = Icons.Default.Close,
                contentDescription = stringResource(UiR.string.ui_selection_close),
                onClick = { onEvent(LibraryEvent.SelectionCleared) },
            )
        }

        ProvideTextStyle(MaterialTheme.typography.titleMedium) {
            SelectedCount(count = count, modifier = Modifier.weight(1f))
        }

        TachiSelectionPicks(
            onSelectAll = { onEvent(LibraryEvent.AllSelected) },
            onInvert = { onEvent(LibraryEvent.SelectionInverted) },
        )
    }
}

@Composable
private fun SelectedCount(
    count: Int,
    modifier: Modifier = Modifier,
) {
    TachiSelectionCount(
        count = count,
        modifier = modifier,
        label = { picked ->
            pluralStringResource(id = R.plurals.library_selected_count, count = picked, picked)
        },
    )
}

private enum class SelectionDialog { NONE, CATEGORIES, DOWNLOADS, REMOVE }

/**
 * The actions on the picked works, as many and in the same order whatever is picked, with the less used ones under
 * "More". Read and download offer what is still missing from a pick, and the way back once no pick misses it.
 */
@Composable
internal fun LibrarySelectionActions(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dialog by rememberSaveable { mutableStateOf(SelectionDialog.NONE) }
    val status = state.pickStatus
    val close = { dialog = SelectionDialog.NONE }

    TachiSelectionActions(
        actions =
            listOf(
                readAction(isRead = status.hasUnread, onEvent = onEvent),
                ConnectedAction(
                    icon = painterResource(R.drawable.ic_label_24dp),
                    label = stringResource(R.string.library_categories),
                    description = stringResource(R.string.library_move_to_categories),
                    onClick = { dialog = SelectionDialog.CATEGORIES },
                ),
                if (status.hasMissing || !status.hasDownloads) {
                    downloadAction(isEnabled = status.hasMissing, onEvent = onEvent)
                } else {
                    deleteAction(onClick = { dialog = SelectionDialog.DOWNLOADS })
                },
            ),
        modifier = modifier,
    ) { isOpen, onDismiss ->
        LibrarySelectionMenu(
            state = state,
            status = status,
            isOpen = isOpen,
            onDismiss = onDismiss,
            onEvent = onEvent,
            onDialog = { opened -> dialog = opened },
        )
    }

    when (dialog) {
        SelectionDialog.NONE -> {}

        SelectionDialog.CATEGORIES -> {
            LibraryCategorySheet(picks = { state.categoryPicks() }, onEvent = onEvent, onDismiss = close)
        }

        SelectionDialog.DOWNLOADS -> {
            LibraryDownloadsDialog(
                count = state.selectedKeys.size,
                onConfirm = {
                    close()
                    onEvent(LibraryEvent.SelectionRemoved(isFromLibrary = false))
                },
                onDismiss = close,
            )
        }

        SelectionDialog.REMOVE -> {
            LibraryRemoveDialog(
                count = state.selectedKeys.size,
                onConfirm = {
                    close()
                    onEvent(LibraryEvent.SelectionRemoved(isFromLibrary = true))
                },
                onDismiss = close,
            )
        }
    }
}

@Composable
private fun readAction(
    isRead: Boolean,
    onEvent: (LibraryEvent) -> Unit,
): ConnectedAction =
    ConnectedAction(
        icon = painterResource(if (isRead) R.drawable.ic_done_all_24dp else R.drawable.ic_eye_off_outline_24dp),
        label = stringResource(if (isRead) R.string.library_read else R.string.library_unread),
        description = stringResource(if (isRead) R.string.library_mark_as_read else R.string.library_mark_as_unread),
        onClick = { onEvent(LibraryEvent.SelectionMarkedRead(isRead = isRead)) },
    )

@Composable
private fun deleteAction(onClick: () -> Unit): ConnectedAction =
    ConnectedAction(
        icon = painterResource(R.drawable.ic_delete_24dp),
        label = stringResource(UiR.string.ui_delete),
        description = stringResource(R.string.library_remove_downloads),
        onClick = onClick,
    )

@Composable
private fun downloadAction(
    isEnabled: Boolean,
    onEvent: (LibraryEvent) -> Unit,
): ConnectedAction {
    var isOpen by remember { mutableStateOf(false) }

    return ConnectedAction(
        icon = painterResource(R.drawable.ic_file_download_24dp),
        label = stringResource(UiR.string.ui_download),
        isActive = isOpen,
        isEnabled = isEnabled,
        menu = {
            TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
                LibraryDownloadItems { amount ->
                    isOpen = false
                    onEvent(LibraryEvent.SelectionDownloaded(amount))
                }
            }
        },
        onClick = { isOpen = true },
    )
}

// The way back for picks that differ, then the works themselves, other picks, and removing them at the end.
@Suppress("LongParameterList") // The picks, the menu's place and where its items lead.
@Composable
private fun LibrarySelectionMenu(
    state: LibraryUiState,
    status: LibraryPickStatus,
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onEvent: (LibraryEvent) -> Unit,
    onDialog: (SelectionDialog) -> Unit,
) {
    val isReadMixed = status.hasUnread && status.hasRead
    val isDownloadMixed = status.hasMissing && status.hasDownloads
    val pick = { event: LibraryEvent ->
        onDismiss()
        onEvent(event)
    }

    val open = { dialog: SelectionDialog ->
        onDismiss()
        onDialog(dialog)
    }

    TachiDropdownMenu(expanded = isOpen, onDismissRequest = onDismiss) {
        if (isReadMixed) {
            LibraryMenuItem(
                label = stringResource(R.string.library_mark_as_unread),
                icon = R.drawable.ic_eye_off_outline_24dp,
                onClick = { pick(LibraryEvent.SelectionMarkedRead(isRead = false)) },
            )
        }

        if (isDownloadMixed) {
            LibraryMenuItem(
                label = stringResource(R.string.library_remove_downloads),
                icon = R.drawable.ic_delete_24dp,
                onClick = { open(SelectionDialog.DOWNLOADS) },
            )
        }

        if (isReadMixed || isDownloadMixed) TachiMenuDivider()

        OnlineItems(state = state, onEvent = pick)
        LibraryMenuItem(
            label = stringResource(R.string.library_select_unread),
            icon = UiR.drawable.ic_select_all_24dp,
            onClick = { pick(LibraryEvent.UnreadSelected) },
        )
        LibraryMenuItem(
            label = stringResource(R.string.library_select_novels),
            icon = UiR.drawable.ic_book_24dp,
            onClick = { pick(LibraryEvent.NovelsSelected) },
        )
        TachiMenuDivider()
        TachiMenuAction(
            label = stringResource(R.string.library_remove_from_library),
            icon = painterResource(R.drawable.ic_heart_off_24dp),
            isDestructive = true,
            onClick = { open(SelectionDialog.REMOVE) },
        )
    }
}

// A local work keeps its details in its files, and has no source to leave or web address to share.
@Composable
private fun ColumnScope.OnlineItems(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
) {
    val migrationKeys = state.migrationKeys

    if (state.isBulkEditable) {
        LibraryMenuItem(
            label = stringResource(UiR.string.ui_edit),
            icon = R.drawable.ic_edit_24dp,
            onClick = { onEvent(LibraryEvent.SelectionEditClicked) },
        )
    }

    if (migrationKeys.isNotEmpty()) {
        LibraryMenuItem(
            label = stringResource(R.string.library_migrate),
            icon = R.drawable.ic_swap_horiz_24dp,
            onClick = { onEvent(LibraryEvent.MigrateClicked(migrationKeys)) },
        )
    }

    if (state.isShareable) {
        LibraryMenuItem(
            label = stringResource(UiR.string.ui_share),
            icon = R.drawable.ic_share_24dp,
            onClick = { onEvent(LibraryEvent.SelectionShared) },
        )
    }

    if (state.isBulkEditable || migrationKeys.isNotEmpty() || state.isShareable) TachiMenuDivider()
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
