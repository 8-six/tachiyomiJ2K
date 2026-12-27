package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryBulkAction
import eu.kanade.tachiyomi.feature.manga.state.EntryMassAction
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val NEXT_FIVE = 5

/** What J2K's toolbar offers for many chapters at once, from what the list holds now. */
internal data class EntryMassChoices(
    val hasDownloads: Boolean,
    val hasBookmarks: Boolean,
    val hasUnread: Boolean,
    val hasRead: Boolean,
)

internal val EntryUiState.massChoices: EntryMassChoices
    get() =
        EntryMassChoices(
            hasDownloads = !header.isLocal && downloads.values.any { it.status == ChapterDownloadStatus.DOWNLOADED },
            hasBookmarks = chapters.any { row -> row.isBookmarked },
            hasUnread = chapters.any { row -> !row.isRead },
            hasRead = chapters.any { row -> row.isRead },
        )

/** J2K's download icon: next, next 5, a custom range, every unread chapter or every chapter. */
@Composable
internal fun EntryDownloadMenuButton(
    isEnabled: Boolean,
    onAction: (EntryMassAction) -> Unit,
    onSelectionEvent: (EntrySelectionEvent) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    val pick = { action: () -> Unit ->
        isOpen = false
        action()
    }

    Box {
        TachiTooltip(label = stringResource(R.string.entry_download)) {
            TachiIconButton(onClick = { isOpen = true }, enabled = isEnabled) {
                Icon(
                    painter = painterResource(UiR.drawable.ic_file_download_24dp),
                    contentDescription = stringResource(R.string.entry_download),
                )
            }
        }

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            MassEntry(stringResource(R.string.entry_download_next), R.drawable.ic_arrow_downward_24dp) {
                pick { onAction(EntryMassAction.DOWNLOAD_NEXT) }
            }

            MassEntry(
                label = pluralStringResource(id = R.plurals.entry_download_next_count, count = NEXT_FIVE, NEXT_FIVE),
                icon = R.drawable.ic_arrow_downward_24dp,
            ) {
                pick { onAction(EntryMassAction.DOWNLOAD_NEXT_5) }
            }

            MassEntry(stringResource(R.string.entry_download_custom_range), R.drawable.ic_select_all_24dp) {
                pick { onSelectionEvent(EntrySelectionEvent.RangeStarted(EntryBulkAction.DOWNLOAD)) }
            }

            MassEntry(stringResource(R.string.entry_download_unread), R.drawable.ic_eye_down_24dp) {
                pick { onAction(EntryMassAction.DOWNLOAD_UNREAD) }
            }

            MassEntry(stringResource(R.string.entry_download_all), R.drawable.ic_file_download_24dp) {
                pick { onAction(EntryMassAction.DOWNLOAD_ALL) }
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

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(question)) },
        confirmButton = {
            if (confirm == R.string.entry_delete) {
                TachiDestructiveButton(onClick = onConfirm) { Text(stringResource(confirm)) }
            } else {
                TachiTextButton(onClick = onConfirm) { Text(stringResource(confirm)) }
            }
        },
        dismissButton = { TachiTextButton(onClick = onDismiss) { Text(stringResource(R.string.entry_edit_cancel)) } },
    )
}

@Composable
private fun MassEntry(
    label: String,
    icon: Int,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(label) },
        leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
        onClick = onClick,
    )
}
