package eu.kanade.tachiyomi.feature.manga.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryBulkAction
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.bulkActions
import eu.kanade.tachiyomi.feature.manga.state.downloadedPickCount

const val ENTRY_SELECTION_TOOLBAR_TAG = "entry_selection_toolbar"

/**
 * The bulk actions on the chapters picked in [state], on a floating toolbar where the read button sits. Deleting
 * downloads asks first, as J2K's mass delete does.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EntrySelectionToolbar(
    state: EntryUiState,
    onAction: (EntryBulkAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDescending = state.listSettings.shown.isDescending
    var isConfirmingDelete by rememberSaveable { mutableStateOf(false) }

    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier.testTag(ENTRY_SELECTION_TOOLBAR_TAG),
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
    ) {
        state.bulkActions.forEach { action ->
            TachiTooltip(label = stringResource(action.label)) {
                TachiIconButton(
                    onClick = {
                        if (action == EntryBulkAction.DELETE_DOWNLOAD) isConfirmingDelete = true else onAction(action)
                    },
                ) {
                    Icon(
                        painter = painterResource(action.icon(isDescending)),
                        contentDescription = stringResource(action.label),
                    )
                }
            }
        }
    }

    if (isConfirmingDelete) {
        val count = state.downloadedPickCount

        TachiAlertDialog(
            onDismissRequest = { isConfirmingDelete = false },
            title = {
                Text(pluralStringResource(R.plurals.entry_delete_downloads_question, count, count))
            },
            confirmButton = {
                TachiTextButton(
                    onClick = {
                        isConfirmingDelete = false
                        onAction(EntryBulkAction.DELETE_DOWNLOAD)
                    },
                ) {
                    Text(stringResource(R.string.entry_delete))
                }
            },
            dismissButton = {
                TachiTextButton(onClick = { isConfirmingDelete = false }) {
                    Text(stringResource(R.string.entry_edit_cancel))
                }
            },
        )
    }
}

private val EntryBulkAction.label: Int
    @StringRes get() =
        when (this) {
            EntryBulkAction.MARK_READ -> R.string.entry_mark_read
            EntryBulkAction.MARK_UNREAD -> R.string.entry_mark_unread
            EntryBulkAction.MARK_PREVIOUS_READ -> R.string.entry_mark_previous_read
            EntryBulkAction.BOOKMARK -> R.string.entry_bookmark
            EntryBulkAction.REMOVE_BOOKMARK -> R.string.entry_remove_bookmark
            EntryBulkAction.DOWNLOAD -> R.string.entry_download
            EntryBulkAction.DELETE_DOWNLOAD -> R.string.entry_delete_downloads
        }

// J2K points the "previous" eye the way earlier chapters lie: down in a descending list.
@DrawableRes
private fun EntryBulkAction.icon(isDescending: Boolean): Int {
    val previous = if (isDescending) R.drawable.ic_eye_down_24dp else R.drawable.ic_eye_up_24dp

    return when (this) {
        EntryBulkAction.MARK_READ -> R.drawable.ic_done_all_24dp
        EntryBulkAction.MARK_UNREAD -> R.drawable.ic_eye_off_24dp
        EntryBulkAction.MARK_PREVIOUS_READ -> previous
        EntryBulkAction.BOOKMARK -> R.drawable.ic_bookmark_outline_24dp
        EntryBulkAction.REMOVE_BOOKMARK -> R.drawable.ic_bookmark_off_24dp
        EntryBulkAction.DOWNLOAD -> R.drawable.ic_file_download_24dp
        EntryBulkAction.DELETE_DOWNLOAD -> R.drawable.ic_delete_24dp
    }
}
