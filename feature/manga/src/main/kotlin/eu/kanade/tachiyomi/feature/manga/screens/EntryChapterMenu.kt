package eu.kanade.tachiyomi.feature.manga.screens

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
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
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.library.LibraryBookmarkColors
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.actions

// A long chapter title wraps instead of widening the menu.
private val HeaderMaxWidth = 280.dp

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

@Suppress("LongMethod", "CognitiveComplexMethod") // One menu with the read, bookmark, download and link entries.
@Composable
internal fun ChapterMenu(
    chapter: EntryChapterRow,
    isTitleHidden: Boolean,
    onEvent: (EntryChapterEvent) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    var isPickingColor by remember { mutableStateOf(false) }
    val path = chapter.path
    val send = { event: EntryChapterEvent ->
        isOpen = false
        isPickingColor = false
        onEvent(event)
    }

    Box {
        TachiIconButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = stringResource(R.string.entry_chapter_menu),
            onClick = { isOpen = true },
        )

        TachiDropdownMenu(
            expanded = isOpen,
            onDismissRequest = {
                isOpen = false
                isPickingColor = false
            },
        ) {
            if (isPickingColor) {
                EntryMenuTitle(title = R.string.entry_bookmark_color, onBack = { isPickingColor = false })
                BookmarkColorItems(onPick = { color -> send(EntryChapterEvent.BookmarkColorSet(path, color)) })
            } else {
                ChapterMenuHeader(chapter = chapter, isTitleHidden = isTitleHidden)
                MenuItem(
                    label = if (chapter.isRead) R.string.entry_mark_unread else R.string.entry_mark_read,
                    icon = if (chapter.isRead) R.drawable.ic_eye_off_24dp else R.drawable.ic_done_all_24dp,
                    onClick = { send(EntryChapterEvent.ReadToggled(path)) },
                )
                MenuItem(
                    label = R.string.entry_mark_previous_read,
                    icon = R.drawable.ic_eye_down_24dp,
                    onClick = { send(EntryChapterEvent.PreviousMarked(path = path, isRead = true)) },
                )
                MenuItem(
                    label = R.string.entry_mark_previous_unread,
                    icon = R.drawable.ic_eye_up_24dp,
                    onClick = { send(EntryChapterEvent.PreviousMarked(path = path, isRead = false)) },
                )
                MenuItem(
                    label = if (chapter.isBookmarked) R.string.entry_remove_bookmark else R.string.entry_bookmark,
                    icon = if (chapter.isBookmarked) R.drawable.ic_bookmark_off_24dp else R.drawable.ic_bookmark_24dp,
                    onClick = { send(EntryChapterEvent.BookmarkToggled(path)) },
                )
                TachiMenuItem(
                    text = { Text(stringResource(R.string.entry_bookmark_color)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_bookmark_24dp), contentDescription = null) },
                    trailingIcon = {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    },
                    onClick = { isPickingColor = true },
                )

                chapter.download?.actions.orEmpty().forEach { action ->
                    MenuItem(
                        label = action.label(),
                        icon = action.icon(),
                        onClick = { send(EntryChapterEvent.DownloadRequested(path = path, action = action)) },
                    )
                }

                MenuItem(
                    label = if (chapter.isHidden) R.string.entry_unhide_chapter else R.string.entry_hide_chapter,
                    icon = R.drawable.ic_block_24dp,
                    onClick = { send(EntryChapterEvent.HiddenToggled(path)) },
                )

                TachiDivider()
                TachiMenuItem(
                    text = { Text(stringResource(R.string.entry_share)) },
                    leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                    onClick = { send(EntryChapterEvent.Shared(path)) },
                )
                MenuItem(
                    label = R.string.entry_open_in_browser,
                    icon = R.drawable.ic_open_in_webview_24dp,
                    onClick = { send(EntryChapterEvent.OpenedInBrowser(path)) },
                )
            }
        }
    }
}

// J2K's chapter sheet names the chapter and, under it, when it came out and who translated it.
@Composable
private fun ChapterMenuHeader(
    chapter: EntryChapterRow,
    isTitleHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val details = listOfNotNull(uploadedLabel(chapter), chapter.scanlator?.ifBlank { null })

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
