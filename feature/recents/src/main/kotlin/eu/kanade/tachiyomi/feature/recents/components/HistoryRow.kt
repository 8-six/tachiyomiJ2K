package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.HistoryChapter
import eu.kanade.tachiyomi.feature.recents.state.HistoryItem
import eu.kanade.tachiyomi.feature.recents.state.RecentsWorkDownloads
import eu.kanade.tachiyomi.feature.recents.state.button
import java.text.DecimalFormat

/**
 * A J2K History row (`RecentMangaHolder`): the cover opens the series, the row opens its chapter,
 * the cross removes the read date and the arrow unfolds the other chapters read in the same period.
 */
@Suppress("LongParameterList") // The download states change on their own, so they are not part of the shared style.
@Composable
internal fun HistoryRow(
    item: HistoryItem,
    isExpanded: Boolean,
    style: HistoryRowStyle,
    onAction: (HistoryRowAction) -> Unit,
    modifier: Modifier = Modifier,
    downloads: RecentsWorkDownloads = RecentsWorkDownloads(),
) {
    val clicks =
        Modifier.combinedClickable(
            onClick = { onAction(HistoryRowAction.OpenChapter(item.chapter.path)) },
            onLongClick = { onAction(HistoryRowAction.Reset) },
        )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(clicks)
                    .padding(
                        start = LocalTachiSpacing.current.scaled(RecentsRowHorizontal),
                        end = LocalTachiSpacing.current.scaled(4.dp),
                        top = LocalTachiSpacing.current.scaled(8.dp),
                        bottom = LocalTachiSpacing.current.scaled(8.dp),
                    ),
            verticalAlignment = Alignment.Top,
        ) {
            RecentsRowCover(
                model = sourceCover(sourceId = item.work.key.sourceId, url = item.work.coverUrl),
                contentDescription = item.work.title,
                isUniform = style.isUniformCovers,
                isOutlined = style.isOutlineOnCovers,
                modifier = Modifier.clickable { onAction(HistoryRowAction.OpenWork) },
                shared = recentsCoverKey(work = item.work.key, row = "history:${item.chapter.path}"),
            )
            HistoryRowText(
                item = item,
                isExpanded = isExpanded,
                style = style,
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(
                            start = LocalTachiSpacing.current.scaled(RecentsCoverGap),
                            top = LocalTachiSpacing.current.scaled(2.dp),
                        ),
            )
            HistoryRowButtons(
                item = item,
                isExpanded = isExpanded,
                style = style,
                downloads = downloads,
                onAction = onAction,
            )
        }

        if (isExpanded) {
            HistoryExtraChapters(
                chapters = item,
                now = style.now,
                downloads = downloads,
                onAction = onAction,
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
            style = MaterialTheme.typography.titleMedium,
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
            modifier = Modifier.padding(top = LocalTachiSpacing.current.scaled(2.dp)),
        )
    }
}

@Composable
private fun HistoryRowButtons(
    item: HistoryItem,
    isExpanded: Boolean,
    style: HistoryRowStyle,
    downloads: RecentsWorkDownloads,
    onAction: (HistoryRowAction) -> Unit,
) {
    Column {
        downloads.button(chapterPath = item.chapter.path, isRead = item.chapter.isRead)?.let { download ->
            RecentsDownloadButton(
                download = download,
                onAction = { action -> onAction(HistoryRowAction.Download(item.chapter.path, action)) },
            )
        }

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
    downloads: RecentsWorkDownloads,
    onAction: (HistoryRowAction) -> Unit,
) {
    val (shown, hidden) = foldedChapters(chapters.extraChapters)

    val startPadding =
        LocalTachiSpacing.current.scaled(RecentsRowHorizontal) + RecentsCoverWidth +
            LocalTachiSpacing.current.scaled(RecentsCoverGap)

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
                modifier =
                    Modifier
                        .padding(
                            start = startPadding,
                            top = LocalTachiSpacing.current.scaled(4.dp),
                            bottom = LocalTachiSpacing.current.scaled(4.dp),
                        ),
            )
        } else {
            HistoryExtraChapter(
                chapter = chapter,
                now = now,
                startPadding = startPadding,
                downloads = downloads,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun HistoryExtraChapter(
    chapter: HistoryChapter,
    now: Long,
    startPadding: Dp,
    downloads: RecentsWorkDownloads,
    onAction: (HistoryRowAction) -> Unit,
) {
    val download = downloads.button(chapterPath = chapter.path, isRead = chapter.isRead)
    val clicks =
        Modifier.combinedClickable(
            onClick = { onAction(HistoryRowAction.OpenChapter(chapter.path)) },
            onLongClick = {
                onAction(HistoryRowAction.ResetChapter(chapterPath = chapter.path, chapterTitle = chapter.title))
            },
        )

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .then(clicks)
                .padding(
                    start = startPadding,
                    end = LocalTachiSpacing.current.scaled(if (download == null) RecentsRowHorizontal else 4.dp),
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(vertical = LocalTachiSpacing.current.scaled(6.dp))) {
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

        download?.let { shown ->
            RecentsDownloadButton(
                download = shown,
                onAction = { action -> onAction(HistoryRowAction.Download(chapter.path, action)) },
            )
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
            progressText(kind = item.work.kind, left = chapter.pagesLeft.toInt())
                ?.let { progress -> "$read\n$progress" }
                ?: read
        }

        else -> {
            read
        }
    }
}

// A novel has no pages: what it has left is a share of its text, and a chapter not begun says nothing.
@Composable
@ReadOnlyComposable
private fun progressText(
    kind: MediaKind,
    left: Int,
): String? =
    if (kind != MediaKind.NOVEL) {
        pluralStringResource(id = R.plurals.recents_pages_left, count = left, left)
    } else if (left in 1 until WHOLE_NOVEL) {
        stringResource(R.string.recents_novel_read, WHOLE_NOVEL - left)
    } else {
        null
    }

private const val WHOLE_NOVEL = 100
