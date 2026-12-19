package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryBulkAction
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadStatus
import eu.kanade.tachiyomi.feature.manga.state.EntryMassAction
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val NEXT_FIVE = 5

/** What J2K's toolbar offers for many chapters at once, from what the list holds now. */
internal data class EntryMassChoices(
    val isDownloadable: Boolean,
    val hasDownloads: Boolean,
    val hasBookmarks: Boolean,
    val hasUnread: Boolean,
    val hasRead: Boolean,
)

internal val EntryUiState.massChoices: EntryMassChoices
    get() =
        EntryMassChoices(
            isDownloadable = !header.isLocal && chapters.isNotEmpty(),
            hasDownloads = !header.isLocal && downloads.values.any { it.status == EntryDownloadStatus.DOWNLOADED },
            hasBookmarks = chapters.any { row -> row.isBookmarked },
            hasUnread = chapters.any { row -> !row.isRead },
            hasRead = chapters.any { row -> row.isRead },
        )

/** J2K's download icon: next, next 5, a custom range, every unread chapter or every chapter. */
@Composable
internal fun EntryDownloadMenuButton(
    onAction: (EntryMassAction) -> Unit,
    onSelectionEvent: (EntrySelectionEvent) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    val pick = { action: () -> Unit ->
        isOpen = false
        action()
    }

    Box {
        IconButton(onClick = { isOpen = true }) {
            Icon(
                painter = painterResource(UiR.drawable.ic_file_download_24dp),
                contentDescription = stringResource(R.string.entry_download),
            )
        }

        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            MassEntry(stringResource(R.string.entry_download_next)) {
                pick { onAction(EntryMassAction.DOWNLOAD_NEXT) }
            }

            MassEntry(pluralStringResource(id = R.plurals.entry_download_next_count, count = NEXT_FIVE, NEXT_FIVE)) {
                pick { onAction(EntryMassAction.DOWNLOAD_NEXT_5) }
            }

            MassEntry(stringResource(R.string.entry_download_custom_range)) {
                pick { onSelectionEvent(EntrySelectionEvent.RangeStarted(EntryBulkAction.DOWNLOAD)) }
            }

            MassEntry(stringResource(R.string.entry_download_unread)) {
                pick { onAction(EntryMassAction.DOWNLOAD_UNREAD) }
            }

            MassEntry(stringResource(R.string.entry_download_all)) { pick { onAction(EntryMassAction.DOWNLOAD_ALL) } }
        }
    }
}

/**
 * The overflow's mark all and remove downloads entries. Remove downloads opens its own list in place, as J2K's
 * submenu does; [onPick] closes the overflow first.
 */
@Composable
internal fun EntryMassOverflowEntries(
    choices: EntryMassChoices,
    onPick: (() -> Unit) -> Unit,
    onAction: (EntryMassAction) -> Unit,
    onSelectionEvent: (EntrySelectionEvent) -> Unit,
) {
    var isRemoveOpen by remember { mutableStateOf(false) }

    if (choices.hasUnread) {
        MassEntry(stringResource(R.string.entry_mark_all_read)) { onPick { onAction(EntryMassAction.MARK_ALL_READ) } }
    }

    if (choices.hasRead) {
        MassEntry(stringResource(R.string.entry_mark_all_unread)) {
            onPick { onAction(EntryMassAction.MARK_ALL_UNREAD) }
        }
    }

    if (choices.hasDownloads) {
        Box {
            MassEntry(stringResource(R.string.entry_remove_downloads)) { isRemoveOpen = true }

            DropdownMenu(expanded = isRemoveOpen, onDismissRequest = { isRemoveOpen = false }) {
                MassEntry(stringResource(R.string.entry_remove_all)) { onPick { onAction(EntryMassAction.REMOVE_ALL) } }

                if (choices.hasBookmarks) {
                    MassEntry(stringResource(R.string.entry_remove_non_bookmarked)) {
                        onPick { onAction(EntryMassAction.REMOVE_NON_BOOKMARKED) }
                    }
                }

                MassEntry(stringResource(R.string.entry_remove_read)) {
                    onPick { onAction(EntryMassAction.REMOVE_READ) }
                }

                MassEntry(stringResource(R.string.entry_download_custom_range)) {
                    onPick { onSelectionEvent(EntrySelectionEvent.RangeStarted(EntryBulkAction.DELETE_DOWNLOAD)) }
                }
            }
        }
    }
}

/** J2K asks before it removes downloads or marks every chapter. */
@Composable
internal fun EntryMassConfirmDialog(
    action: EntryMassAction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val (question, confirm) =
        when (action) {
            EntryMassAction.MARK_ALL_READ -> {
                R.string.entry_mark_all_read_question to R.string.entry_mark_read
            }

            EntryMassAction.MARK_ALL_UNREAD -> {
                R.string.entry_mark_all_unread_question to R.string.entry_mark_unread
            }

            EntryMassAction.REMOVE_NON_BOOKMARKED -> {
                R.string.entry_remove_non_bookmarked_question to
                    R.string.entry_delete
            }

            EntryMassAction.REMOVE_READ -> {
                R.string.entry_remove_read_question to R.string.entry_delete
            }

            EntryMassAction.REMOVE_ALL,
            EntryMassAction.DOWNLOAD_NEXT,
            EntryMassAction.DOWNLOAD_NEXT_5,
            EntryMassAction.DOWNLOAD_UNREAD,
            EntryMassAction.DOWNLOAD_ALL,
            -> {
                R.string.entry_remove_all_question to R.string.entry_delete
            }
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(stringResource(question)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.entry_edit_cancel)) } },
    )
}

@Composable
private fun MassEntry(
    label: String,
    onClick: () -> Unit,
) {
    DropdownMenuItem(text = { Text(label) }, onClick = onClick)
}
