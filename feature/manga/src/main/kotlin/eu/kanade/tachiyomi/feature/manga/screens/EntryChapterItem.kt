package eu.kanade.tachiyomi.feature.manga.screens

import android.text.format.DateUtils
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.domain.library.LibraryBookmarkColors
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.ChapterNaming
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadAction

private const val READ_ALPHA = 0.6f
private val RowMinHeight = 56.dp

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

/**
 * One chapter row, J2K's card: the title over the date and scanlator, and a round download button. While
 * [isSelecting], a tap picks or unpicks the row and the button gives way to a checkbox; a long press starts the
 * selection or extends it to this row, and one picked chapter offers its menu in the selection bar.
 */
@Suppress("LongParameterList", "LongMethod") // The row, how it shows and its three gestures.
@Composable
internal fun ChapterItem(
    chapter: EntryChapterRow,
    kind: MediaKind,
    isTitleHidden: Boolean,
    isSelecting: Boolean,
    isSelected: Boolean,
    isDownloadable: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEvent: (EntryChapterEvent) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val alpha = if (chapter.isRead || chapter.isHidden) READ_ALPHA else 1f
    val title = chapterTitle(chapter, isTitleHidden)
    val hiddenLabel = stringResource(R.string.entry_chapter_hidden).takeIf { chapter.isHidden }
    val uploaded =
        chapter.uploadDate ?: chapter.uploadedAt.takeIf { millis -> millis > 0 }?.let { millis ->
            DateUtils.getRelativeTimeSpanString(millis).toString()
        }

    val details = listOfNotNull(hiddenLabel, progress(chapter, kind), uploaded, chapter.scanlator)
    val container by animateColorAsState(
        targetValue = if (isSelected) scheme.secondaryContainer else scheme.surfaceContainer,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "row",
    )

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = RowMinHeight)
                .background(container)
                .semantics { if (isSelecting) selected = isSelected }
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    },
                    onLongClickLabel = stringResource(R.string.entry_select),
                )
                .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (chapter.isBookmarked) {
            Box(modifier = Modifier.padding(end = 12.dp)) { BookmarkIcon(color = chapter.bookmarkColor) }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurface.copy(alpha = alpha),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (details.isNotEmpty()) {
                Text(
                    text = details.joinToString(separator = " • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant.copy(alpha = alpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // The checkbox only shows the pick; the whole row takes the tap.
        if (isSelecting) {
            Checkbox(checked = isSelected, onCheckedChange = null, modifier = Modifier.padding(horizontal = 14.dp))
        } else if (isDownloadable) {
            // A local chapter is already a file on the device, so J2K shows no download button.
            ChapterDownloadIcon(chapter = chapter, onEvent = onEvent)
        }
    }
}

@Composable
@ReadOnlyComposable
private fun progress(
    chapter: EntryChapterRow,
    kind: MediaKind,
): String? =
    when {
        chapter.isRead -> stringResource(R.string.entry_chapter_read)
        chapter.position == 0L -> null
        kind == MediaKind.MANGA -> stringResource(R.string.entry_chapter_page, chapter.position + 1)
        else -> stringResource(R.string.entry_chapter_started)
    }

@Composable
private fun BookmarkIcon(color: Int) {
    Icon(
        painter = painterResource(R.drawable.ic_bookmark_24dp),
        contentDescription = stringResource(R.string.entry_bookmarked),
        tint = if (color == 0) MaterialTheme.colorScheme.primary else Color(color),
    )
}

@Suppress("LongMethod", "CognitiveComplexMethod") // One menu with the read, bookmark, download and link entries.
@Composable
internal fun ChapterMenu(
    chapter: EntryChapterRow,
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

        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = {
                isOpen = false
                isPickingColor = false
            },
        ) {
            if (isPickingColor) {
                BookmarkColorItems(onPick = { color -> send(EntryChapterEvent.BookmarkColorSet(path, color)) })
            } else {
                MenuItem(
                    label = if (chapter.isRead) R.string.entry_mark_unread else R.string.entry_mark_read,
                    onClick = { send(EntryChapterEvent.ReadToggled(path)) },
                )
                MenuItem(
                    label = R.string.entry_mark_previous_read,
                    onClick = { send(EntryChapterEvent.PreviousMarked(path = path, isRead = true)) },
                )
                MenuItem(
                    label = R.string.entry_mark_previous_unread,
                    onClick = { send(EntryChapterEvent.PreviousMarked(path = path, isRead = false)) },
                )
                MenuItem(
                    label = if (chapter.isBookmarked) R.string.entry_remove_bookmark else R.string.entry_bookmark,
                    onClick = { send(EntryChapterEvent.BookmarkToggled(path)) },
                )
                MenuItem(label = R.string.entry_bookmark_color, onClick = { isPickingColor = true })

                chapter.download?.actions.orEmpty().forEach { action ->
                    MenuItem(
                        label = action.label(),
                        onClick = { send(EntryChapterEvent.DownloadRequested(path = path, action = action)) },
                    )
                }

                MenuItem(
                    label = if (chapter.isHidden) R.string.entry_unhide_chapter else R.string.entry_hide_chapter,
                    onClick = { send(EntryChapterEvent.HiddenToggled(path)) },
                )

                HorizontalDivider()
                MenuItem(label = R.string.entry_share, onClick = { send(EntryChapterEvent.Shared(path)) })
                MenuItem(
                    label = R.string.entry_open_in_browser,
                    onClick = { send(EntryChapterEvent.OpenedInBrowser(path)) },
                )
            }
        }
    }
}

@Composable
private fun BookmarkColorItems(onPick: (Int) -> Unit) {
    MenuItem(label = R.string.entry_bookmark, onClick = { onPick(0) })

    BookmarkColorNames.forEach { (name, label) ->
        val color = LibraryBookmarkColors.colorForName(name) ?: 0

        DropdownMenuItem(
            text = { Text(stringResource(label)) },
            leadingIcon = { BookmarkIcon(color = color) },
            onClick = { onPick(color) },
        )
    }
}

@Composable
private fun MenuItem(
    label: Int,
    onClick: () -> Unit,
) {
    DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = onClick)
}

internal fun EntryDownloadAction.label(): Int =
    when (this) {
        EntryDownloadAction.DOWNLOAD -> R.string.entry_download
        EntryDownloadAction.START_NOW -> R.string.entry_download_start_now
        EntryDownloadAction.CANCEL -> R.string.entry_download_cancel
        EntryDownloadAction.DELETE -> R.string.entry_download_delete
        EntryDownloadAction.RETRY -> R.string.entry_download_retry
    }

@Composable
@ReadOnlyComposable
private fun chapterTitle(
    chapter: EntryChapterRow,
    isTitleHidden: Boolean,
): String {
    val number = chapter.number ?: return chapter.title
    val label = stringResource(R.string.entry_chapter_number, number)

    return when {
        isTitleHidden || chapter.naming == ChapterNaming.NUMBER_ONLY -> {
            label
        }

        chapter.naming == ChapterNaming.NUMBER_AND_TITLE && !chapter.title.namesNumber(number) -> {
            stringResource(R.string.entry_chapter_number_title, number, chapter.title)
        }

        else -> {
            chapter.title
        }
    }
}

// True when [number] stands in the title as a whole number, so "Route 10" does not name chapter 1.
private fun String.namesNumber(number: String): Boolean {
    var from = indexOf(number)

    while (from >= 0) {
        val before = getOrNull(from - 1)
        val after = getOrNull(from + number.length)

        if (before?.isDigit() != true && after?.isDigit() != true) return true

        from = indexOf(number, from + 1)
    }

    return false
}
