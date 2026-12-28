package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.ChapterDownloadButton
import eu.kanade.tachiyomi.core.ui.components.TachiCardDepth
import eu.kanade.tachiyomi.core.ui.components.TachiFoldArrow
import eu.kanade.tachiyomi.core.ui.components.TachiSwipeDirection
import eu.kanade.tachiyomi.core.ui.components.TachiSwipeRow
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiFold
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.RecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsItem
import eu.kanade.tachiyomi.feature.recents.state.RecentsItemChapter
import eu.kanade.tachiyomi.feature.recents.state.RecentsRow
import eu.kanade.tachiyomi.feature.recents.state.RecentsWorkDownloads
import eu.kanade.tachiyomi.feature.recents.state.button
import eu.kanade.tachiyomi.feature.recents.state.canDownload
import eu.kanade.tachiyomi.feature.recents.state.requests

private val SwipeIconEdge = 24.dp

// With the room the download button keeps around its circle, 24 dp stand between the two.
private val ArrowEnd = 12.dp

/** A row of a day: a work with its chapter or chapters, or one of the chapters under it. */
@Suppress("LongParameterList") // The row, its place on the card and what it is drawn with.
@Composable
internal fun RecentsItemRow(
    row: RecentsRow,
    downloads: RecentsWorkDownloads,
    isOutlined: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    actions: RecentsRowActions,
    modifier: Modifier = Modifier,
) {
    TachiCardDepth(isOpened = row is RecentsRow.Chapter || row is RecentsRow.More) {
        val place = modifier.tachiCardRow(isFirst = isFirst, isLast = isLast)

        when (row) {
            is RecentsRow.First -> {
                ChapterRow(
                    item = row.item,
                    chapter = row.chapter,
                    downloads = downloads,
                    actions = actions,
                    modifier = place,
                ) { press, trailing ->
                    RecentsWorkRow(
                        title = row.item.work.title,
                        line = row.item.line(row.chapter),
                        cover = { ItemCover(item = row.item, isOutlined = isOutlined, actions = actions) },
                        modifier = press,
                        isRead = row.chapter.isRead,
                        trailing = { trailing() },
                    )
                }
            }

            is RecentsRow.Chapter -> {
                ChapterRow(
                    item = row.item,
                    chapter = row.chapter,
                    downloads = downloads,
                    actions = actions,
                    modifier = place,
                ) { press, trailing ->
                    RecentsChildRow(
                        line = row.item.line(row.chapter),
                        modifier = press,
                        isRead = row.chapter.isRead,
                        trailing = { trailing() },
                    )
                }
            }

            is RecentsRow.Joined -> {
                JoinedRow(
                    row = row,
                    downloads = downloads,
                    isOutlined = isOutlined,
                    actions = actions,
                    modifier = place,
                )
            }

            is RecentsRow.More -> {
                MoreRow(row = row, actions = actions, modifier = place)
            }
        }
    }
}

@Suppress("LongParameterList") // The chapter, its button and what the row is built from.
@Composable
private fun ChapterRow(
    item: RecentsItem,
    chapter: RecentsItemChapter,
    downloads: RecentsWorkDownloads,
    actions: RecentsRowActions,
    modifier: Modifier = Modifier,
    content: @Composable (press: Modifier, trailing: @Composable () -> Unit) -> Unit,
) {
    val chapters = listOf(chapter)

    SwipeableRow(item = item, chapters = chapters, downloads = downloads, actions = actions, modifier = modifier) {
        val press =
            Modifier
                .tachiCard()
                .clickable { actions.links.onChapter(item.work, chapter.path) }
                .readAction(item = item, chapters = chapters, actions = actions)

        content(press) { DownloadButton(item = item, chapters = chapters, downloads = downloads, actions = actions) }
    }
}

@Composable
private fun JoinedRow(
    row: RecentsRow.Joined,
    downloads: RecentsWorkDownloads,
    isOutlined: Boolean,
    actions: RecentsRowActions,
    modifier: Modifier = Modifier,
) {
    val item = row.item
    val chapters = item.chapters
    val onToggle = { _: Boolean -> actions.onEvent(RecentsEvent.ItemToggled(item.key)) }

    SwipeableRow(item = item, chapters = chapters, downloads = downloads, actions = actions, modifier = modifier) {
        RecentsWorkRow(
            title = item.work.title,
            line = chaptersLine(chapters.map { chapter -> chapter.number }),
            cover = { ItemCover(item = item, isOutlined = isOutlined, actions = actions) },
            modifier =
                Modifier
                    .tachiCard()
                    .tachiFold(isExpanded = row.isOpen, onExpandedChange = onToggle)
                    .readAction(item = item, chapters = chapters, actions = actions),
            isRead = item.isRead,
        ) {
            TachiFoldArrow(isExpanded = row.isOpen, modifier = Modifier.padding(end = scaled(ArrowEnd)))
            DownloadButton(item = item, chapters = chapters, downloads = downloads, actions = actions)
        }
    }
}

@Composable
private fun MoreRow(
    row: RecentsRow.More,
    actions: RecentsRowActions,
    modifier: Modifier = Modifier,
) {
    RecentsChildRow(
        line =
            pluralStringResource(
                id = R.plurals.recents_show_more_chapters,
                count = row.hidden,
                row.hidden,
            ),
        modifier =
            modifier.clickable(role = Role.Button) {
                actions.onEvent(RecentsEvent.ItemToggled(row.item.key))
            },
        isAction = true,
    )
}

// Right downloads and left marks read, and the row slides back.
@Suppress("LongParameterList", "UnstableCollections") // The chapters belong to the item, which is immutable.
@Composable
private fun SwipeableRow(
    item: RecentsItem,
    chapters: List<RecentsItemChapter>,
    downloads: RecentsWorkDownloads,
    actions: RecentsRowActions,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    TachiSwipeRow(
        onSwipe = { direction ->
            when (direction) {
                TachiSwipeDirection.START_TO_END -> {
                    val requests =
                        downloads.requests(
                            work = item.work.key,
                            chapters = chapters,
                            action = ChapterDownloadAction.DOWNLOAD,
                        )

                    actions.onEvent(RecentsEvent.DownloadsRequested(requests))
                }

                TachiSwipeDirection.END_TO_START -> {
                    actions.onReadToggle(item, chapters)
                }
            }
        },
        background = { direction, _ ->
            SwipeBackground(direction = direction, isRead = chapters.all { chapter -> chapter.isRead })
        },
        modifier = modifier,
        isStartToEndEnabled = downloads.canDownload(chapters),
        isSpringingBack = true,
        content = content,
    )
}

@Composable
private fun SwipeBackground(
    direction: TachiSwipeDirection,
    isRead: Boolean,
) {
    val isDownload = direction == TachiSwipeDirection.START_TO_END
    val icon =
        when {
            isDownload -> R.drawable.ic_file_download_24dp
            isRead -> R.drawable.ic_eye_off_24dp
            else -> R.drawable.ic_done_all_24dp
        }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = if (isDownload) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = scaled(SwipeIconEdge)),
        )
    }
}

@Composable
private fun ItemCover(
    item: RecentsItem,
    isOutlined: Boolean,
    actions: RecentsRowActions,
) {
    RecentsWorkCover(
        work = item.work,
        isOutlined = isOutlined,
        contentDescription = stringResource(R.string.recents_open_work, item.work.title),
        modifier = Modifier.clickable(role = Role.Button) { actions.links.onWork(item.work) },
    )
}

@Suppress("UnstableCollections") // As above.
@Composable
private fun DownloadButton(
    item: RecentsItem,
    chapters: List<RecentsItemChapter>,
    downloads: RecentsWorkDownloads,
    actions: RecentsRowActions,
) {
    downloads.button(chapters)?.let { download ->
        ChapterDownloadButton(
            download = download,
            onAction = { action ->
                val requests = downloads.requests(work = item.work.key, chapters = chapters, action = action)

                actions.onEvent(RecentsEvent.DownloadsRequested(requests))
            },
        )
    }
}

// The swipe to the left for a screen reader. The one to the right is the download button.
@Suppress("UnstableCollections") // As above.
@Composable
@ReadOnlyComposable
private fun Modifier.readAction(
    item: RecentsItem,
    chapters: List<RecentsItemChapter>,
    actions: RecentsRowActions,
): Modifier {
    val isRead = chapters.all { chapter -> chapter.isRead }
    val label = stringResource(if (isRead) R.string.recents_mark_unread else R.string.recents_mark_read)

    return semantics {
        customActions =
            listOf(
                CustomAccessibilityAction(label) {
                    actions.onReadToggle(item, chapters)
                    true
                },
            )
    }
}

// Two versions of a chapter have the same title, so each says who made it.
private fun RecentsItem.line(chapter: RecentsItemChapter): String {
    val isRepeated =
        chapters.any { other ->
            other.path != chapter.path && (other.title == chapter.title || other.number.isSameAs(chapter.number))
        }

    return if (isRepeated && !chapter.scanlator.isNullOrBlank()) {
        chapter.title + PART_SEPARATOR + chapter.scanlator
    } else {
        chapter.title
    }
}

private fun Double?.isSameAs(other: Double?): Boolean = this != null && this >= 0.0 && this == other
