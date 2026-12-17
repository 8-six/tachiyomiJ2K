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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.HistoryItem
import java.text.DecimalFormat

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
                    .padding(start = RecentsRowHorizontal, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            CoverImage(
                model = item.work.coverUrl,
                contentDescription = item.work.title,
                shape = MaterialTheme.shapes.small,
                modifier =
                    Modifier
                        .size(width = RecentsCoverWidth, height = RecentsCoverHeight)
                        .clickable { onAction(HistoryRowAction.OpenWork) },
            )
            HistoryRowText(
                item = item,
                isExpanded = isExpanded,
                style = style,
                modifier = Modifier.weight(1f).padding(start = RecentsCoverGap, top = 2.dp),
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
    val chapterColor = recentsChapterColor(item.chapter.isRead)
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

        if (style.areExtrasShown && item.extraChapters.isNotEmpty()) {
            RecentsExpandButton(isExpanded = isExpanded, onClick = { onAction(HistoryRowAction.ToggleExpanded) })
        }
    }
}

@Composable
private fun HistoryExtraChapters(
    chapters: HistoryItem,
    now: Long,
    onChapterClick: (String) -> Unit,
) {
    val (shown, hidden) = foldedChapters(chapters.extraChapters)

    val startPadding = RecentsRowHorizontal + RecentsCoverWidth + RecentsCoverGap

    shown.forEach { chapter ->
        if (chapter == null) {
            Text(
                text =
                    pluralStringResource(
                        id = R.plurals.recents_and_more,
                        count = hidden,
                        hidden,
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
                        .padding(start = startPadding, end = RecentsRowHorizontal, top = 6.dp, bottom = 6.dp),
            ) {
                Text(
                    text = chapter.title,
                    color = recentsChapterColor(chapter.isRead),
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
