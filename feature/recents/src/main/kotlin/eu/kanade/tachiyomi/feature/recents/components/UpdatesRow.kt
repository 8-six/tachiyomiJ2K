package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.RecentsChapterDownload
import eu.kanade.tachiyomi.feature.recents.state.RecentsWorkDownloads
import eu.kanade.tachiyomi.feature.recents.state.UpdatesChapter
import eu.kanade.tachiyomi.feature.recents.state.UpdatesItem
import eu.kanade.tachiyomi.feature.recents.state.button

/**
 * A J2K Updates row (`RecentMangaHolder`): the cover opens the series, the row opens the new
 * chapter and the arrow unfolds the other chapters fetched that day. Without "Show updated time"
 * the row is J2K's small one, with a 40dp cover and no date line.
 */
@Suppress("LongParameterList") // The date line and download states differ per row, so they are not in the style.
@Composable
internal fun UpdatesRow(
    item: UpdatesItem,
    isExpanded: Boolean,
    style: UpdatesRowStyle,
    onAction: (UpdatesRowAction) -> Unit,
    modifier: Modifier = Modifier,
    body: UpdatesRowBody = UpdatesRowBody.UpdateDate,
    downloads: RecentsWorkDownloads = RecentsWorkDownloads(),
) {
    val isSmall = !style.isUpdatedTimeShown

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { onAction(UpdatesRowAction.OpenChapter(item.chapter.path)) }
                    .padding(
                        start = LocalTachiSpacing.current.scaled(RecentsRowHorizontal),
                        end = LocalTachiSpacing.current.scaled(4.dp),
                        top = LocalTachiSpacing.current.scaled(6.dp),
                        bottom = LocalTachiSpacing.current.scaled(6.dp),
                    ),
            verticalAlignment = if (isSmall) Alignment.CenterVertically else Alignment.Top,
        ) {
            RecentsRowCover(
                model = item.work.coverUrl,
                contentDescription = item.work.title,
                isUniform = style.isUniformCovers,
                isOutlined = style.isOutlineOnCovers,
                modifier = Modifier.clickable { onAction(UpdatesRowAction.OpenWork) },
                shared = recentsCoverKey(work = item.work.key, row = "updates:${item.chapter.path}"),
                isSmall = isSmall,
            )

            UpdatesRowText(
                item = item,
                isExpanded = isExpanded,
                style = style,
                body = body,
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(
                            start = LocalTachiSpacing.current.scaled(RecentsCoverGap),
                            top = LocalTachiSpacing.current.scaled(2.dp),
                        ),
            )

            downloads.button(chapterPath = item.chapter.path, isRead = item.chapter.isRead)?.let { download ->
                RecentsDownloadButton(
                    download = download,
                    onAction = { action -> onAction(UpdatesRowAction.Download(item.chapter.path, action)) },
                )
            }

            if (item.extraChapters.isNotEmpty()) {
                RecentsExpandButton(isExpanded = isExpanded, onClick = { onAction(UpdatesRowAction.ToggleExpanded) })
            }
        }

        if (isExpanded) {
            UpdatesExtraChapters(
                item = item,
                isSmall = isSmall,
                downloads = downloads,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun UpdatesRowText(
    item: UpdatesItem,
    isExpanded: Boolean,
    style: UpdatesRowStyle,
    body: UpdatesRowBody,
    modifier: Modifier = Modifier,
) {
    val workLine = item.work.title to MaterialTheme.colorScheme.onSurface
    val chapterLine = item.chapter.title to recentsChapterColor(item.chapter.isRead)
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

        if (style.isUpdatedTimeShown) {
            Text(
                text = updatesBody(item = item, isExpanded = isExpanded, style = style, body = body),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = LocalTachiSpacing.current.scaled(2.dp)),
            )
        }
    }
}

@Composable
private fun UpdatesExtraChapters(
    item: UpdatesItem,
    isSmall: Boolean,
    downloads: RecentsWorkDownloads,
    onAction: (UpdatesRowAction) -> Unit,
) {
    val (shown, hidden) = foldedChapters(item.extraChapters)
    val cover = if (isSmall) RecentsSmallCover else RecentsCoverWidth
    val startPadding =
        LocalTachiSpacing.current.scaled(RecentsRowHorizontal) + cover +
            LocalTachiSpacing.current.scaled(RecentsCoverGap)

    shown.forEach { chapter ->
        if (chapter == null) {
            Text(
                text = pluralStringResource(id = R.plurals.recents_and_more, count = hidden, hidden),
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
            UpdatesExtraChapter(
                chapter = chapter,
                scanlator = chapter.scanlator?.takeIf { hasScanlatorConflict(item = item, chapter = chapter) },
                startPadding = startPadding,
                download = downloads.button(chapterPath = chapter.path, isRead = chapter.isRead),
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun UpdatesExtraChapter(
    chapter: UpdatesChapter,
    scanlator: String?,
    startPadding: Dp,
    download: RecentsChapterDownload?,
    onAction: (UpdatesRowAction) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onAction(UpdatesRowAction.OpenChapter(chapter.path)) }
                .padding(
                    start = startPadding,
                    end =
                        if (download ==
                            null
                        ) {
                            LocalTachiSpacing.current.scaled(RecentsRowHorizontal)
                        } else {
                            LocalTachiSpacing.current.scaled(4.dp)
                        },
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(vertical = LocalTachiSpacing.current.scaled(6.dp)),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = chapter.title,
                color = recentsChapterColor(chapter.isRead),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (scanlator != null) {
                Text(
                    text = scanlator,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        download?.let { shown ->
            RecentsDownloadButton(
                download = shown,
                onAction = { action -> onAction(UpdatesRowAction.Download(chapter.path, action)) },
            )
        }
    }
}

// J2K names the group when two fetched chapters share a number, so the copies can be told apart.
private fun hasScanlatorConflict(
    item: UpdatesItem,
    chapter: UpdatesChapter,
): Boolean {
    val number = chapter.number?.takeIf { it >= 0.0 } ?: return false
    val all = listOf(item.chapter) + item.extraChapters

    return !chapter.scanlator.isNullOrBlank() && all.count { other -> other.number == number } > 1
}

// `RecentMangaHolder.updateBody`: the Updates view's date, or the Recents wording for a new chapter
// or a new addition.
@Composable
@ReadOnlyComposable
private fun updatesBody(
    item: UpdatesItem,
    isExpanded: Boolean,
    style: UpdatesRowStyle,
    body: UpdatesRowBody,
): String {
    val chapter = item.chapter
    val fetched = timeSpan(label = R.string.recents_fetched, time = chapter.dateFetch, now = style.now)
    val updated = timeSpan(label = R.string.recents_updated, time = chapter.dateUpload, now = style.now)
    val date =
        when (body) {
            is UpdatesRowBody.Added -> timeSpan(label = R.string.recents_added, time = body.at, now = style.now)
            UpdatesRowBody.FetchedAndUpdated -> "$fetched\n$updated"
            UpdatesRowBody.UpdateDate -> if (style.isSortedByFetch) fetched else updated
        }

    val extras = item.extraChapters.size

    return if (!isExpanded && extras > 0) {
        "$date\n" + pluralStringResource(id = R.plurals.recents_and_more, count = extras, extras)
    } else {
        date
    }
}
