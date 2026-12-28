package eu.kanade.tachiyomi.feature.manga.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryBulkAction
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.bulkActions
import eu.kanade.tachiyomi.feature.manga.state.downloadedPickCount
import eu.kanade.tachiyomi.core.ui.R as UiR

const val ENTRY_SELECTION_TOOLBAR_TAG = "entry_selection_toolbar"

private val MenuGap = 12.dp

/**
 * The bulk actions that would change the picks, as one row of buttons, and "More" with the rest while there is some.
 * How many are picked shows in the top bar.
 */
@Composable
internal fun EntrySelectionBar(
    state: EntryUiState,
    onAction: (EntryBulkAction) -> Unit,
    /** What "More" opens, over its end of the bar; null leaves the button out. */
    menu: (@Composable (isOpen: Boolean, onDismiss: () -> Unit) -> Unit)?,
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    val insets = ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)

    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.windowInsetsPadding(insets).padding(scaled(FloatingPanelPadding)),
        ) {
            Box(modifier = Modifier.widthIn(max = FloatingPanelMaxWidth)) {
                BulkActions(
                    state = state,
                    onAction = onAction,
                    more = menu?.let { moreAction(isOpen = isMenuOpen, onClick = { isMenuOpen = true }) },
                )

                // Clear of the bar, which has the color of the menu.
                Box(modifier = Modifier.align(Alignment.TopEnd).offset(y = -scaled(MenuGap))) {
                    menu?.invoke(isMenuOpen) { isMenuOpen = false }
                }
            }
        }
    }
}

@Composable
private fun moreAction(
    isOpen: Boolean,
    onClick: () -> Unit,
): ConnectedAction =
    ConnectedAction(
        icon = rememberVectorPainter(Icons.Filled.MoreVert),
        label = stringResource(R.string.entry_action_more),
        description = stringResource(UiR.string.ui_more_options),
        isActive = isOpen,
        onClick = onClick,
    )

// Deleting downloads asks first, as J2K does.
@Composable
private fun BulkActions(
    state: EntryUiState,
    onAction: (EntryBulkAction) -> Unit,
    more: ConnectedAction?,
) {
    var isConfirmingDelete by rememberSaveable { mutableStateOf(false) }

    ConnectedActions(
        actions =
            state.bulkActions.map { action ->
                ConnectedAction(
                    icon = painterResource(action.icon),
                    label = stringResource(action.shortLabel),
                    description = stringResource(action.label),
                    onClick = {
                        if (action == EntryBulkAction.DELETE_DOWNLOAD) isConfirmingDelete = true else onAction(action)
                    },
                )
            } + listOfNotNull(more),
        modifier = Modifier.testTag(ENTRY_SELECTION_TOOLBAR_TAG),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
        }
