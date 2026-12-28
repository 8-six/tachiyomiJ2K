package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.TachiCardDepth
import eu.kanade.tachiyomi.core.ui.components.TachiFoldArrow
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSwipeRow
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiFold
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.HistoryChapter
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.HistoryItem

private const val WHOLE_NOVEL = 100
private val ArrowEnd = 8.dp
private val DeleteEdge = 24.dp
private val PlayCircle = 32.dp
private val PlayIcon = 20.dp

/** A work in the History, with the chapter that was read last or, when there are several, all of them in one line. */
@Suppress("LongParameterList") // The row, its place on the card and what it is drawn with.
@Composable
internal fun HistoryRow(
    item: HistoryItem,
    isOpen: Boolean,
    isOutlined: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    dates: RecentsDates,
    actions: HistoryRowActions,
    modifier: Modifier = Modifier,
) {
    val chapters = item.readChapters
    val isFold = chapters.size > 1
    val press =
        if (isFold) {
            Modifier.tachiFold(
                isExpanded = isOpen,
                onExpandedChange = { actions.onEvent(HistoryEvent.ExpandToggled(item.key)) },
            )
        } else {
            Modifier.chapterPress(item = item, chapter = chapters.first(), actions = actions)
        }

    RemovableRow(
        onRemove = { actions.onRemove(item, chapters) },
        modifier = modifier.tachiCardRow(isFirst = isFirst, isLast = isLast),
    ) { removal ->
        RecentsWorkRow(
            title = item.work.title,
            line = if (isFold) chapters.line(dates) else chapters.first().line(item = item, dates = dates),
            cover = {
                RecentsWorkCover(
                    work = item.work,
                    isOutlined = isOutlined,
                    contentDescription = stringResource(R.string.recents_open_work, item.work.title),
                    modifier = Modifier.clickable(role = Role.Button) { actions.links.onWork(item.work) },
                )
            },
            modifier = Modifier.tachiCard().then(press).then(removal),
        ) {
            if (isFold) TachiFoldArrow(isExpanded = isOpen, modifier = Modifier.padding(end = scaled(ArrowEnd)))
            ContinueButton(work = item.work) { actions.links.onChapter(item.work, item.nextChapterPath) }
        }
    }
}

/** One of the chapters of an open [HistoryRow]. */
@Suppress("LongParameterList") // The chapter, its place on the card and what it is drawn with.
@Composable
internal fun HistoryChapterRow(
    item: HistoryItem,
    chapter: HistoryChapter,
    isLast: Boolean,
    dates: RecentsDates,
    actions: HistoryRowActions,
    modifier: Modifier = Modifier,
) {
    TachiCardDepth {
        RemovableRow(
            onRemove = { actions.onRemove(item, listOf(chapter)) },
            modifier = modifier.tachiCardRow(isFirst = false, isLast = isLast),
        ) { removal ->
            RecentsChildRow(
                line = chapter.line(item = item, dates = dates),
                modifier =
                    Modifier
                        .tachiCard()
                        .chapterPress(item = item, chapter = chapter, actions = actions)
                        .then(removal),
            )
        }
    }
}

@Composable
@ReadOnlyComposable
private fun Modifier.chapterPress(
    item: HistoryItem,
    chapter: HistoryChapter,
    actions: HistoryRowActions,
): Modifier =
    combinedClickable(
        onLongClickLabel = stringResource(R.string.recents_remove_history),
        onLongClick = { actions.onReset(item, chapter) },
        onClick = { actions.links.onChapter(item.work, chapter.path) },
    )

// A swipe to the left takes the row away. Its content gets the same action for a screen reader.
@Composable
private fun RemovableRow(
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (removal: Modifier) -> Unit,
) {
    val label = stringResource(R.string.recents_remove_history)

    TachiSwipeRow(
        onSwipe = { onRemove() },
        background = { _, _ -> RemovalBackground() },
        modifier = modifier,
        isStartToEndEnabled = false,
    ) {
        content(
            Modifier.semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(label) {
                            onRemove()
                            true
                        },
                    )
            },
        )
    }
}

@Composable
private fun RemovalBackground() {
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(end = scaled(DeleteEdge)),
        )
    }
}

@Composable
private fun ContinueButton(
    work: RecentsWork,
    onClick: () -> Unit,
) {
    val label = stringResource(R.string.recents_continue_reading, work.title)

    TachiTooltip(label = label) {
        TachiIconButton(onClick = onClick) {
            Box(
                modifier =
                    Modifier.size(PlayCircle).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(PlayIcon),
                )
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun List<HistoryChapter>.line(dates: RecentsDates): String {
    val read = if (all { chapter -> chapter.isRead }) stringResource(R.string.recents_chapters_read) else null

    return listOfNotNull(
        chaptersLine(map { chapter -> chapter.number }),
        read,
        dates.time(first().readAt.toLocalTime()),
    ).joinToString(PART_SEPARATOR)
}

@Composable
@ReadOnlyComposable
private fun HistoryChapter.line(
    item: HistoryItem,
    dates: RecentsDates,
): String {
    val date = readAt.toLocalDate()
    // A week of chapters stands under the day of the last one.
    val day = if (date == item.date) null else dates.day(date = date, today = item.date)

    return listOfNotNull(
        chapterLine(title = title, number = number),
        progressText(item.work.kind),
        day,
        dates.time(readAt.toLocalTime()),
    ).joinToString(PART_SEPARATOR)
}

// A novel has no pages: what it has left is a share of its text, and a chapter not begun says nothing.
@Composable
@ReadOnlyComposable
private fun HistoryChapter.progressText(kind: MediaKind): String? =
    when {
        isRead -> {
            stringResource(R.string.recents_chapter_read)
        }

        kind != MediaKind.NOVEL -> {
            if (position > 0) stringResource(R.string.recents_page, position + 1) else null
        }

        pagesLeft in 1 until WHOLE_NOVEL -> {
            stringResource(R.string.recents_novel_read, WHOLE_NOVEL - pagesLeft)
        }

        else -> {
            null
        }
    }
