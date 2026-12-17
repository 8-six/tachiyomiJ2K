package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.HistoryChapter
import eu.kanade.tachiyomi.feature.recents.state.HistoryItem
import java.text.DecimalFormat

private val CoverWidth = 60.dp
private val CoverHeight = 80.dp
private val CoverGap = 12.dp
private val RowHorizontal = 16.dp
private const val MAX_EXTRA_CHAPTERS = 20

/**
 * A J2K History row (`RecentMangaHolder`): the cover opens the series, the row opens its chapter,
 * the cross removes the read date and the arrow unfolds the other chapters read in the same period.
 */
@Composable
internal fun HistoryRow(
    item: HistoryItem,
    isExpanded: Boolean,
    style: HistoryRowStyle,
    onAction: (HistoryRowAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { onAction(HistoryRowAction.OpenChapter(item.chapter.path)) }
                    .padding(start = RowHorizontal, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            CoverImage(
                model = item.work.coverUrl,
                contentDescription = item.work.title,
                shape = MaterialTheme.shapes.small,
                modifier =
                    Modifier
                        .size(width = CoverWidth, height = CoverHeight)
                        .clickable { onAction(HistoryRowAction.OpenWork) },
            )
            HistoryRowText(
                item = item,
                isExpanded = isExpanded,
                style = style,
                modifier = Modifier.weight(1f).padding(start = CoverGap, top = 2.dp),
            )
            HistoryRowButtons(item = item, isExpanded = isExpanded, style = style, onAction = onAction)
        }

        if (isExpanded) {
            HistoryExtraChapters(
                chapters = item,
                now = style.now,
                onChapterClick = { path -> onAction(HistoryRowAction.OpenChapter(path)) },
            )
        }
    }
}

@Composable
private fun HistoryRowText(
    item: HistoryItem,
    isExpanded: Boolean,
    style: HistoryRowStyle,
    modifier: Modifier = Modifier,
) {
    val chapterColor = chapterColor(item.chapter)
    val workColor = MaterialTheme.colorScheme.onSurface
    val workLine = item.work.title to workColor
    val chapterLine = item.chapter.title to chapterColor
    val first = if (style.isTitleFirst) workLine else chapterLine
    val second = if (style.isTitleFirst) chapterLine else workLine

    Column(modifier = modifier) {
        Text(
            text = first.first,
            color = first.second,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = second.first,
            color = second.second,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = historyBody(item = item, isExpanded = isExpanded, now = style.now),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun HistoryRowButtons(
    item: HistoryItem,
    isExpanded: Boolean,
    style: HistoryRowStyle,
    onAction: (HistoryRowAction) -> Unit,
) {
    Column {
        if (style.isRemoveButtonShown) {
            TachiIconButton(
                icon = Icons.Default.Close,
                contentDescription = stringResource(R.string.recents_remove_history),
                onClick = { onAction(HistoryRowAction.Remove) },
            )
        }

        if (item.extraChapters.isNotEmpty()) {
            TachiIconButton(
                icon = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription =
                    stringResource(if (isExpanded) R.string.recents_show_less else R.string.recents_show_more),
                onClick = { onAction(HistoryRowAction.ToggleExpanded) },
            )
        }
    }
}

// J2K keeps long folds short: the first and last ten chapters around an "and N more" line.
@Composable
private fun HistoryExtraChapters(
    chapters: HistoryItem,
    now: Long,
    onChapterClick: (String) -> Unit,
) {
    val extras = chapters.extraChapters
    val shown =
        if (extras.size > MAX_EXTRA_CHAPTERS + 1) {
            extras.take(MAX_EXTRA_CHAPTERS / 2) + null + extras.takeLast(MAX_EXTRA_CHAPTERS / 2)
        } else {
            extras
        }

    val startPadding = RowHorizontal + CoverWidth + CoverGap

    shown.forEach { chapter ->
        if (chapter == null) {
            Text(
                text =
                    pluralStringResource(
                        id = R.plurals.recents_and_more,
                        count = extras.size - MAX_EXTRA_CHAPTERS,
                        extras.size - MAX_EXTRA_CHAPTERS,
                    ),
                color = MaterialTheme.colorScheme.outline,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = startPadding, top = 4.dp, bottom = 4.dp),
            )
        } else {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { onChapterClick(chapter.path) }
                        .padding(start = startPadding, end = RowHorizontal, top = 6.dp, bottom = 6.dp),
            ) {
                Text(
                    text = chapter.title,
                    color = chapterColor(chapter),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = timeSpan(label = R.string.recents_read, time = chapter.lastRead, now = now),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

// J2K greys read chapters out (`ChapterUtil.readColor`).
@Composable
@ReadOnlyComposable
private fun chapterColor(chapter: HistoryChapter): Color =
    if (chapter.isRead) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface

// `RecentMangaHolder.updateBody` for the History view.
@Composable
@ReadOnlyComposable
private fun historyBody(
    item: HistoryItem,
    isExpanded: Boolean,
    now: Long,
): String {
    val read = timeSpan(label = R.string.recents_read, time = item.lastRead, now = now)
    val chapter = item.chapter

    return when {
        item.isNextChapter -> {
            val last = item.extraChapters.first()
            val number = last.number?.takeIf { it > 0.0 }
            val lastRead =
                if (number == null) {
                    stringResource(R.string.recents_last_read, last.title)
                } else {
                    stringResource(R.string.recents_last_read_chapter, DecimalFormat("#.###").format(number))
                }

            if (isExpanded) lastRead else "$read\n$lastRead"
        }

        chapter.pagesLeft > 0 && !chapter.isRead -> {
            val pages = chapter.pagesLeft.toInt()

            "$read\n" + pluralStringResource(id = R.plurals.recents_pages_left, count = pages, pages)
        }

        else -> {
            read
        }
    }
}
