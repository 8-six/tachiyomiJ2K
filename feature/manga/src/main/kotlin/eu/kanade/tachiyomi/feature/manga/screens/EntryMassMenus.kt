package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPages
import eu.kanade.tachiyomi.core.ui.components.TachiMenuTitle
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryBulkAction
import eu.kanade.tachiyomi.feature.manga.state.EntryMassAction
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val NEXT_FIVE = 5

private enum class DownloadPage { DOWNLOAD, REMOVE }

/**
 * J2K's download icon: the next chapters, the unread ones, every one or a range, and under them what removes downloads,
 * in place of the same menu.
 */
@Composable
internal fun EntryDownloadMenuButton(
    isEnabled: Boolean,
    choices: EntryMassChoices,
    onAction: (EntryMassAction) -> Unit,
    onSelectionEvent: (EntrySelectionEvent) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf(DownloadPage.DOWNLOAD) }
    val pick = { action: () -> Unit ->
        isOpen = false
        action()
    }

    Box {
        TachiTooltip(label = stringResource(UiR.string.ui_download)) {
            TachiIconButton(
                onClick = {
                    page = DownloadPage.DOWNLOAD
                    isOpen = true
                },
                enabled = isEnabled,
            ) {
                Icon(
                    painter = painterResource(UiR.drawable.ic_file_download_24dp),
                    contentDescription = stringResource(UiR.string.ui_download),
                )
            }
        }

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            TachiMenuPages(page = page) { shown ->
                when (shown) {
                    DownloadPage.DOWNLOAD -> {
                        DownloadEntries(
                            choices = choices,
                            onAction = { action -> pick { onAction(action) } },
                            onRange = { pick { onSelectionEvent(downloadRange) } },
                            onRemove = { page = DownloadPage.REMOVE },
                        )
                    }

                    DownloadPage.REMOVE -> {
                        TachiMenuTitle(
                            title = stringResource(R.string.entry_remove_downloads),
                            onBack = { page = DownloadPage.DOWNLOAD },
                        )
                        RemoveEntries(
                            choices = choices,
                            onAction = { action -> pick { onAction(action) } },
                            onRange = { pick { onSelectionEvent(removalRange) } },
                        )
                    }
                }
            }
        }
    }
}

private val downloadRange = EntrySelectionEvent.RangeStarted(EntryBulkAction.DOWNLOAD)
private val removalRange = EntrySelectionEvent.RangeStarted(EntryBulkAction.DELETE_DOWNLOAD)

@Composable
private fun DownloadEntries(
    choices: EntryMassChoices,
    onAction: (EntryMassAction) -> Unit,
    onRange: () -> Unit,
    onRemove: () -> Unit,
) {
    MassEntry(
        label = stringResource(R.string.entry_download_next),
        icon = R.drawable.ic_arrow_downward_24dp,
        isEnabled = choices.hasUnread,
    ) {
        onAction(EntryMassAction.DOWNLOAD_NEXT)
    }

    MassEntry(
        label = pluralStringResource(id = R.plurals.entry_download_next_count, count = NEXT_FIVE, NEXT_FIVE),
        icon = R.drawable.ic_chevron_double_down_24dp,
        isEnabled = choices.hasUnread,
    ) {
        onAction(EntryMassAction.DOWNLOAD_NEXT_5)
    }

    MassEntry(
        label = stringResource(R.string.entry_download_unread),
        icon = R.drawable.ic_eye_down_24dp,
        isEnabled = choices.hasUnread,
    ) {
        onAction(EntryMassAction.DOWNLOAD_UNREAD)
    }

    MassEntry(label = stringResource(R.string.entry_download_all), icon = UiR.drawable.ic_file_download_24dp) {
        onAction(EntryMassAction.DOWNLOAD_ALL)
    }

    MassEntry(
        label = stringResource(R.string.entry_download_custom_range),
        icon = UiR.drawable.ic_select_all_24dp,
        onClick = onRange,
    )

    TachiMenuDivider()
    MassEntry(
        label = stringResource(R.string.entry_remove_downloads),
        icon = R.drawable.ic_download_off_24dp,
        isEnabled = choices.hasDownloads,
        hasMore = true,
        onClick = onRemove,
    )
}

@Composable
private fun RemoveEntries(
    choices: EntryMassChoices,
    onAction: (EntryMassAction) -> Unit,
    onRange: () -> Unit,
) {
    MassEntry(
        label = stringResource(R.string.entry_remove_read),
        icon = R.drawable.ic_done_all_24dp,
        isEnabled = choices.hasRead,
    ) {
        onAction(EntryMassAction.REMOVE_READ)
    }

    MassEntry(
        label = stringResource(R.string.entry_remove_non_bookmarked),
        icon = R.drawable.ic_bookmark_outline_24dp,
        isEnabled = choices.hasBookmarks,
    ) {
        onAction(EntryMassAction.REMOVE_NON_BOOKMARKED)
    }

    MassEntry(label = stringResource(R.string.entry_remove_all), icon = R.drawable.ic_delete_24dp) {
        onAction(EntryMassAction.REMOVE_ALL)
    }

    MassEntry(
        label = stringResource(R.string.entry_download_custom_range),
        icon = UiR.drawable.ic_select_all_24dp,
        onClick = onRange,
    )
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
                    UiR.string.ui_delete
            }

            EntryMassAction.REMOVE_READ -> {
                R.string.entry_remove_read_question to UiR.string.ui_delete
            }

            EntryMassAction.REMOVE_ALL,
            EntryMassAction.DOWNLOAD_NEXT,
            EntryMassAction.DOWNLOAD_NEXT_5,
            EntryMassAction.DOWNLOAD_UNREAD,
            EntryMassAction.DOWNLOAD_ALL,
            -> {
                R.string.entry_remove_all_question to UiR.string.ui_delete
            }
        }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(question)) },
        confirmButton = {
            if (confirm == UiR.string.ui_delete) {
                TachiDestructiveButton(onClick = onConfirm) { Text(stringResource(confirm)) }
            } else {
                TachiTextButton(onClick = onConfirm) { Text(stringResource(confirm)) }
            }
        },
        dismissButton = { TachiTextButton(onClick = onDismiss) { Text(stringResource(UiR.string.ui_cancel)) } },
    )
}

@Composable
private fun MassEntry(
    label: String,
    icon: Int,
    isEnabled: Boolean = true,
    hasMore: Boolean = false,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(label) },
        leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
        trailingIcon =
            if (hasMore) {
                { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            } else {
                null
            },
        enabled = isEnabled,
        onClick = onClick,
    )
}
