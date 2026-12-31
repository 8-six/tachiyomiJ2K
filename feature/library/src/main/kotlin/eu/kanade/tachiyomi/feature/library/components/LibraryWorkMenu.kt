package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPages
import eu.kanade.tachiyomi.core.ui.components.TachiMenuTitle
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

private enum class WorkMenuPage { ROOT, DOWNLOAD }

/** What a long press on [entry] offers. Its categories and its removal open over the page, through [actions]. */
@Composable
internal fun LibraryWorkMenu(
    entry: LibraryEntryItem,
    actions: LibraryGridActions,
    onDismiss: () -> Unit,
) {
    var page by remember { mutableStateOf(WorkMenuPage.ROOT) }
    val keys = setOf(entry.key)
    val send = { event: LibraryEvent ->
        onDismiss()
        actions.onEvent(event)
    }

    TachiDropdownMenu(expanded = true, onDismissRequest = onDismiss) {
        TachiMenuPages(page = page) { shown ->
            when (shown) {
                WorkMenuPage.ROOT -> {
                    WorkItems(entry = entry, actions = actions, send = send, onDownload = {
                        page = WorkMenuPage.DOWNLOAD
                    }, onDismiss = onDismiss)
                }

                WorkMenuPage.DOWNLOAD -> {
                    TachiMenuTitle(
                        title = stringResource(UiR.string.ui_download),
                        onBack = { page = WorkMenuPage.ROOT },
                    )
                    LibraryDownloadItems { amount ->
                        send(LibraryEvent.SelectionDownloaded(amount = amount, keys = keys))
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkItems(
    entry: LibraryEntryItem,
    actions: LibraryGridActions,
    send: (LibraryEvent) -> Unit,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isUnread = entry.unreadCount > 0

    if (isUnread) {
        TachiMenuItem(
            text = { Text(text = stringResource(R.string.library_continue)) },
            leadingIcon = { Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null) },
            onClick = { send(LibraryEvent.StartReadingClicked(entry.key)) },
        )
    }

    LibraryMenuItem(
        label = stringResource(UiR.string.ui_download),
        icon = R.drawable.ic_file_download_24dp,
        onClick = onDownload,
        trailingIcon = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
    )
    LibraryMenuItem(
        label = stringResource(R.string.library_categories),
        icon = R.drawable.ic_label_outline_24dp,
        onClick = {
            onDismiss()
            actions.onCategories(entry.key)
        },
    )
    LibraryMenuItem(
        label = stringResource(if (isUnread) R.string.library_mark_as_read else R.string.library_mark_as_unread),
        icon = if (isUnread) R.drawable.ic_done_all_24dp else R.drawable.ic_eye_off_outline_24dp,
        onClick = { send(LibraryEvent.SelectionMarkedRead(isRead = isUnread, keys = setOf(entry.key))) },
    )
    TachiMenuDivider()
    LibraryMenuItem(
        label = stringResource(R.string.library_select),
        icon = UiR.drawable.ic_select_all_24dp,
        onClick = { send(LibraryEvent.EntrySelectionToggled(entry.key)) },
    )
    LibraryMenuItem(
        label = stringResource(UiR.string.ui_remove),
        icon = R.drawable.ic_delete_outline_24dp,
        onClick = {
            onDismiss()
            actions.onRemove(entry.key)
        },
    )
}
