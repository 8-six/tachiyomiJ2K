package eu.kanade.tachiyomi.feature.manga.screens

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuTitle
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.library.LibraryBookmarkColors
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.components.icon
import eu.kanade.tachiyomi.feature.manga.components.label
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryEpubEvent
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.actions
import eu.kanade.tachiyomi.feature.manga.state.extraBulkActions
import eu.kanade.tachiyomi.feature.manga.state.isSelectionEpubExportable
import eu.kanade.tachiyomi.feature.manga.state.pickedChapter
import eu.kanade.tachiyomi.core.ui.R as UiR

// A long chapter title wraps instead of widening the menu.
private val HeaderMaxWidth = 280.dp

// The selection bar has a button for each.
private val BarDownloadActions = setOf(ChapterDownloadAction.DOWNLOAD, ChapterDownloadAction.DELETE)

// The colors J2K's bookmark menu offers, by the names the library filter also reads.
private val BookmarkColorNames =
    listOf(
        "red" to R.string.entry_color_red,
        "orange" to R.string.entry_color_orange,
        "yellow" to R.string.entry_color_yellow,
        "green" to R.string.entry_color_green,
        "blue" to R.string.entry_color_blue,
        "purple" to R.string.entry_color_purple,
        "pink" to R.string.entry_color_pink,
    )

/** Whether the selection bar's "More" has something to open. */
internal val EntryUiState.hasSelectionMenu: Boolean
    get() = pickedChapter != null || extraBulkActions.isNotEmpty() || isSelectionEpubExportable

/**
 * What the selection bar has no button for. One picked chapter gets all of J2K's chapter sheet; several get the bulk
 * actions left over. A novel adds "Export as EPUB" while a pick is downloaded.
 */
@Composable
internal fun EntrySelectionMenu(
    state: EntryUiState,
    isOpen: Boolean,
    onDismiss: () -> Unit,
    actions: EntryActions,
) {
    var isPickingColor by remember { mutableStateOf(false) }
    val chapter = state.pickedChapter
    val close = {
        isPickingColor = false
        onDismiss()
    }

    val send = { event: EntryChapterEvent ->
        close()
        actions.onChapterEvent(event)
        actions.onSelectionEvent(EntrySelectionEvent.Cleared)
    }

    TachiDropdownMenu(expanded = isOpen, onDismissRequest = close) {
        if (chapter != null && isPickingColor) {
            TachiMenuTitle(title = stringResource(R.string.entry_bookmark_color), onBack = { isPickingColor = false })
            BookmarkColorItems(
                onPick = { color -> send(EntryChapterEvent.BookmarkColorSet(path = chapter.path, color = color)) },
            )
        } else {
            if (chapter != null) {
                ChapterMenuHeader(
                    chapter = chapter,
                    kind = state.kind,
                    isTitleHidden = state.listSettings.shown.isTitleHidden,
                )
                ChapterItems(chapter = chapter, onEvent = send, onPickColor = { isPickingColor = true })
            }

            state.extraBulkActions.forEach { action ->
                MenuItem(
                    label = action.label,
                    icon = action.icon,
                    onClick = {
                        close()
                        actions.onBulkAction(action)
                    },
                )
            }

            if (state.isSelectionEpubExportable) {
                MenuItem(
                    label = R.string.entry_export_epub,
                    icon = UiR.drawable.ic_book_24dp,
                    onClick = {
                        close()
                        actions.onWorkEvent(EntryEpubEvent.Opened)
                    },
                )
            }

            if (chapter != null) {
                TachiDivider()
                LinkItems(path = chapter.path, onEvent = send)
            }
        }
    }
}

@Composable
private fun ColumnScope.ChapterItems(
    chapter: EntryChapterRow,
    onEvent: (EntryChapterEvent) -> Unit,
    onPickColor: () -> Unit,
) {
    val path = chapter.path

    MenuItem(
        label = R.string.entry_mark_previous_read,
        icon = R.drawable.ic_done_all_24dp,
        onClick = { onEvent(EntryChapterEvent.PreviousMarked(path = path, isRead = true)) },
    )
    MenuItem(
        label = R.string.entry_mark_previous_unread,
        icon = R.drawable.ic_eye_off_24dp,
        onClick = { onEvent(EntryChapterEvent.PreviousMarked(path = path, isRead = false)) },
    )
    TachiMenuItem(
        text = { Text(stringResource(R.string.entry_bookmark_color)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_bookmark_24dp), contentDescription = null) },
        trailingIcon = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        onClick = onPickColor,
    )

    (chapter.download?.actions.orEmpty() - BarDownloadActions).forEach { action ->
        MenuItem(
            label = action.label(),
            icon = action.icon(),
            onClick = { onEvent(EntryChapterEvent.DownloadRequested(path = path, action = action)) },
        )
    }

    MenuItem(
        label = if (chapter.isHidden) R.string.entry_unhide_chapter else R.string.entry_hide_chapter,
        icon = R.drawable.ic_block_24dp,
        onClick = { onEvent(EntryChapterEvent.HiddenToggled(path)) },
    )
}

@Composable
private fun ColumnScope.LinkItems(
    path: String,
    onEvent: (EntryChapterEvent) -> Unit,
) {
    TachiMenuItem(
        text = { Text(stringResource(UiR.string.ui_share)) },
        leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
        onClick = { onEvent(EntryChapterEvent.Shared(path)) },
    )
    MenuItem(
        label = UiR.string.ui_open_in_webview,
        icon = R.drawable.ic_open_in_webview_24dp,
        onClick = { onEvent(EntryChapterEvent.OpenedInBrowser(path)) },
    )
}

// J2K's chapter sheet names the chapter and, under it, what its row says.
@Composable
private fun ChapterMenuHeader(
    chapter: EntryChapterRow,
    kind: MediaKind,
    isTitleHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val details = chapterDetails(chapter, kind)

    Column(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .widthIn(max = HeaderMaxWidth)
                    .padding(horizontal = spacing.medium, vertical = spacing.small),
        ) {
            Text(text = chapterTitle(chapter, isTitleHidden), style = MaterialTheme.typography.titleSmall)

            if (details.isNotEmpty()) {
                Text(
                    text = details.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (chapter.readAt > 0) {
                val ago = DateUtils.getRelativeTimeSpanString(chapter.readAt).toString()

                Text(
                    text = stringResource(R.string.entry_chapter_last_read, ago),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        TachiDivider()
    }
}

@Composable
private fun BookmarkColorItems(onPick: (Int) -> Unit) {
    MenuItem(label = R.string.entry_bookmark, icon = R.drawable.ic_bookmark_24dp, onClick = { onPick(0) })

    BookmarkColorNames.forEach { (name, label) ->
        val color = LibraryBookmarkColors.colorForName(name) ?: 0

        TachiMenuItem(
            text = { Text(stringResource(label)) },
            leadingIcon = { BookmarkIcon(color = color) },
            onClick = { onPick(color) },
        )
    }
}

@Composable
private fun MenuItem(
    label: Int,
    icon: Int,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
        onClick = onClick,
    )
}

private fun ChapterDownloadAction.icon(): Int =
    when (this) {
        ChapterDownloadAction.DOWNLOAD, ChapterDownloadAction.RETRY -> R.drawable.ic_file_download_24dp
        ChapterDownloadAction.START_NOW -> R.drawable.ic_arrow_downward_24dp
        ChapterDownloadAction.CANCEL -> R.drawable.ic_download_off_24dp
        ChapterDownloadAction.DELETE -> R.drawable.ic_delete_24dp
    }
