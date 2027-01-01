package eu.kanade.tachiyomi.feature.manga.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.ConnectedAction
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionActions
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryBulkAction
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.arePicksDownloadable
import eu.kanade.tachiyomi.feature.manga.state.bulkActions
import eu.kanade.tachiyomi.feature.manga.state.downloadedPickCount
import eu.kanade.tachiyomi.core.ui.R as UiR

const val ENTRY_SELECTION_TOOLBAR_TAG = "entry_selection_toolbar"

/** The bulk actions of the picks and "More" with the rest. Deleting downloads asks first, as J2K does. */
@Composable
internal fun EntrySelectionBar(
    state: EntryUiState,
    onAction: (EntryBulkAction) -> Unit,
    menu: @Composable (isOpen: Boolean, onDismiss: () -> Unit, onAction: (EntryBulkAction) -> Unit) -> Unit,
) {
    var isConfirmingDelete by rememberSaveable { mutableStateOf(false) }
    val request = { action: EntryBulkAction ->
        if (action == EntryBulkAction.DELETE_DOWNLOAD) isConfirmingDelete = true else onAction(action)
    }

    TachiSelectionActions(
        actions =
            state.bulkActions.map { action ->
                ConnectedAction(
                    icon = painterResource(action.icon),
                    label = stringResource(action.shortLabel),
                    description = stringResource(action.label),
                    isEnabled = action != EntryBulkAction.DOWNLOAD || state.arePicksDownloadable,
                    onClick = { request(action) },
                )
            },
        modifier = Modifier.testTag(ENTRY_SELECTION_TOOLBAR_TAG),
        menu = { isOpen, onDismiss -> menu(isOpen, onDismiss, request) },
    )

    if (isConfirmingDelete) {
        val count = state.downloadedPickCount

        TachiAlertDialog(
            onDismissRequest = { isConfirmingDelete = false },
            title = {
                Text(pluralStringResource(R.plurals.entry_delete_downloads_question, count, count))
            },
            confirmButton = {
                TachiDestructiveButton(
                    onClick = {
                        isConfirmingDelete = false
                        onAction(EntryBulkAction.DELETE_DOWNLOAD)
                    },
                ) {
                    Text(stringResource(UiR.string.ui_delete))
                }
            },
            dismissButton = {
                TachiTextButton(onClick = { isConfirmingDelete = false }) {
                    Text(stringResource(UiR.string.ui_cancel))
                }
            },
        )
    }
}

// One word, for the room under an icon.
private val EntryBulkAction.shortLabel: Int
    @StringRes get() =
        when (this) {
            EntryBulkAction.MARK_READ -> R.string.entry_action_read
            EntryBulkAction.MARK_UNREAD -> R.string.entry_action_unread
            EntryBulkAction.BOOKMARK -> R.string.entry_action_bookmark
            EntryBulkAction.REMOVE_BOOKMARK -> R.string.entry_action_remove_bookmark
            EntryBulkAction.DOWNLOAD -> UiR.string.ui_download
            EntryBulkAction.DELETE_DOWNLOAD -> UiR.string.ui_delete
            EntryBulkAction.CANCEL_DOWNLOAD -> UiR.string.ui_cancel
            EntryBulkAction.HIDE -> R.string.entry_hide_chapter
            EntryBulkAction.UNHIDE -> R.string.entry_unhide_chapter
        }

internal val EntryBulkAction.label: Int
    @StringRes get() =
        when (this) {
            EntryBulkAction.MARK_READ -> R.string.entry_mark_read
            EntryBulkAction.MARK_UNREAD -> R.string.entry_mark_unread
            EntryBulkAction.BOOKMARK -> R.string.entry_bookmark
            EntryBulkAction.REMOVE_BOOKMARK -> R.string.entry_remove_bookmark
            EntryBulkAction.DOWNLOAD -> UiR.string.ui_download
            EntryBulkAction.DELETE_DOWNLOAD -> R.string.entry_delete_downloads
            EntryBulkAction.CANCEL_DOWNLOAD -> UiR.string.ui_download_cancel
            EntryBulkAction.HIDE -> R.string.entry_hide_chapter
            EntryBulkAction.UNHIDE -> R.string.entry_unhide_chapter
        }

internal val EntryBulkAction.icon: Int
    @DrawableRes get() =
        when (this) {
            EntryBulkAction.MARK_READ -> R.drawable.ic_done_all_24dp
            EntryBulkAction.MARK_UNREAD -> R.drawable.ic_eye_off_24dp
            EntryBulkAction.BOOKMARK -> R.drawable.ic_bookmark_outline_24dp
            EntryBulkAction.REMOVE_BOOKMARK -> R.drawable.ic_bookmark_off_24dp
            EntryBulkAction.DOWNLOAD -> R.drawable.ic_file_download_24dp
            EntryBulkAction.DELETE_DOWNLOAD -> R.drawable.ic_delete_24dp
            EntryBulkAction.CANCEL_DOWNLOAD -> R.drawable.ic_download_off_24dp
            EntryBulkAction.HIDE, EntryBulkAction.UNHIDE -> R.drawable.ic_block_24dp
        }
