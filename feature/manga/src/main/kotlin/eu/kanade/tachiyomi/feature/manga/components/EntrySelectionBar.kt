package eu.kanade.tachiyomi.feature.manga.components

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionBar
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryBulkAction
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.bulkActions
import eu.kanade.tachiyomi.feature.manga.state.downloadedPickCount
import eu.kanade.tachiyomi.core.ui.R as UiR

const val ENTRY_SELECTION_TOOLBAR_TAG = "entry_selection_toolbar"

private val BarMargin = 8.dp
private val BarElevation = 6.dp

/**
 * J2K's action mode, all of it at the bottom: how many are picked with select all, invert and the menu of a single
 * chapter, over the bulk actions that would change the picks. Back ends the selection, as the close button does. A
 * novel adds "Export as EPUB" while [onExportEpub] is set.
 */
@Composable
internal fun EntrySelectionBar(
    state: EntryUiState,
    onEvent: (EntrySelectionEvent) -> Unit,
    onAction: (EntryBulkAction) -> Unit,
    onExportEpub: (() -> Unit)?,
    /** The menu of the one picked chapter. */
    chapterMenu: (@Composable () -> Unit)?,
) {
    BackHandler { onEvent(EntrySelectionEvent.Cleared) }

    Surface(
        modifier = Modifier.padding(scaled(BarMargin)).widthIn(max = FloatingPanelMaxWidth).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shadowElevation = BarElevation,
    ) {
        Column(modifier = Modifier.padding(scaled(FloatingPanelPadding))) {
            SelectionCount(state = state, onEvent = onEvent, onExportEpub = onExportEpub, chapterMenu = chapterMenu)

            // A custom range runs its action on the second tap; there is nothing to pick from in between.
            if (state.selection.rangeAction == null) BulkActions(state = state, onAction = onAction)
        }
    }
}

@Composable
private fun SelectionCount(
    state: EntryUiState,
    onEvent: (EntrySelectionEvent) -> Unit,
    onExportEpub: (() -> Unit)?,
    chapterMenu: (@Composable () -> Unit)?,
) {
    val rangeHint =
        state.selection.rangeAction?.let {
            if (state.selection.paths.isEmpty()) R.string.entry_range_start else R.string.entry_range_end
        }

    TachiSelectionBar(
        count = state.selection.paths.size,
        label = { picked ->
            if (rangeHint != null) {
                stringResource(rangeHint)
            } else {
                pluralStringResource(id = R.plurals.entry_selected_count, count = picked, picked)
            }
        },
        closeDescription = stringResource(R.string.entry_selection_close),
        onClose = { onEvent(EntrySelectionEvent.Cleared) },
        color = Color.Transparent,
    ) {
        onExportEpub?.let { onClick ->
            BarButton(label = R.string.entry_export_epub, icon = UiR.drawable.ic_book_24dp, onClick = onClick)
        }

        BarButton(
            label = R.string.entry_select_all,
            icon = R.drawable.ic_select_all_24dp,
            onClick = { onEvent(EntrySelectionEvent.AllSelected) },
        )
        BarButton(
            label = R.string.entry_select_inverse,
            icon = R.drawable.ic_flip_to_back_24dp,
            onClick = { onEvent(EntrySelectionEvent.Inverted) },
        )
        chapterMenu?.invoke()
    }
}

@Composable
private fun BarButton(
    @StringRes label: Int,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
) {
    TachiTooltip(label = stringResource(label)) {
        TachiIconButton(onClick = onClick) {
            Icon(painter = painterResource(icon), contentDescription = stringResource(label))
        }
    }
}

// Deleting downloads asks first, as J2K does.
@Composable
private fun BulkActions(
    state: EntryUiState,
    onAction: (EntryBulkAction) -> Unit,
) {
    val isDescending = state.listSettings.shown.isDescending
    var isConfirmingDelete by rememberSaveable { mutableStateOf(false) }

    ConnectedActions(
        actions =
            state.bulkActions.map { action ->
                ConnectedAction(
                    icon = painterResource(action.icon(isDescending)),
                    label = stringResource(action.shortLabel),
                    description = stringResource(action.label),
                    onClick = {
                        if (action == EntryBulkAction.DELETE_DOWNLOAD) isConfirmingDelete = true else onAction(action)
                    },
                )
            },
        modifier = Modifier.testTag(ENTRY_SELECTION_TOOLBAR_TAG),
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

// One word, for the room under an icon.
private val EntryBulkAction.shortLabel: Int
    @StringRes get() =
        when (this) {
            EntryBulkAction.MARK_READ -> R.string.entry_action_read
            EntryBulkAction.MARK_UNREAD -> R.string.entry_action_unread
            EntryBulkAction.MARK_PREVIOUS_READ -> R.string.entry_action_previous
            EntryBulkAction.BOOKMARK -> R.string.entry_action_bookmark
            EntryBulkAction.REMOVE_BOOKMARK -> R.string.entry_action_remove_bookmark
            EntryBulkAction.DOWNLOAD -> R.string.entry_download
            EntryBulkAction.DELETE_DOWNLOAD -> R.string.entry_delete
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
