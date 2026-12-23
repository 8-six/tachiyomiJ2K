package eu.kanade.tachiyomi.feature.downloads.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItem
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemStatus
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSectionKind
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent

/**
 * A chapter of the queue as J2K shows it: the [handle] when it can be dragged, the work, the chapter and the menu.
 * The section names the state; a line of its own adds the page progress or the error.
 */
@Composable
internal fun DownloadChapterRow(
    item: DownloadItem,
    kind: DownloadSectionKind,
    onEvent: (DownloadsEvent) -> Unit,
    modifier: Modifier = Modifier,
    handle: (@Composable () -> Unit)? = null,
) {
    val actions = DownloadChapterAction.forSection(kind)
    val status = statusText(item)

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.twoLineRowHeight)
                .padding(
                    start = if (handle == null) TachiTokens.ListHorizontalMargin else TachiTokens.Spacing,
                    end = TachiTokens.Spacing,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        handle?.invoke()

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(vertical = LocalTachiSpacing.current.extraSmall)
                    .semantics(mergeDescendants = true) { stateDescription = status },
        ) {
            Text(
                text = item.workTitle,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.chapterTitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            DownloadChapterStatus(item = item, status = status)
        }

        DownloadOverflowMenu(
            count = actions.size,
            label = { index -> actions[index].label },
            contentDescription = stringResource(R.string.downloads_chapter_actions, item.chapterTitle),
            onSelect = { index -> onEvent(actions[index].event(item.key)) },
        )
    }
}

@Composable
private fun DownloadChapterStatus(
    item: DownloadItem,
    status: String,
    modifier: Modifier = Modifier,
) {
    val isDownloading = item.status == DownloadItemStatus.DOWNLOADING

    if (!isDownloading && item.status != DownloadItemStatus.ERROR) return

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(TachiTokens.Spacing)) {
        Text(
            text = status,
            style = MaterialTheme.typography.bodySmall,
            color = if (isDownloading) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        if (isDownloading) {
            if (item.totalPages == 0) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(progress = { item.progress }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun statusText(item: DownloadItem): String =
    when (item.status) {
        DownloadItemStatus.QUEUED -> stringResource(R.string.downloads_status_queued)
        DownloadItemStatus.DOWNLOADING -> progressText(item)
        DownloadItemStatus.ERROR -> item.error ?: stringResource(R.string.downloads_status_failed)
        DownloadItemStatus.DOWNLOADED -> stringResource(R.string.downloads_status_completed)
    }

@Composable
@ReadOnlyComposable
private fun progressText(item: DownloadItem): String =
    if (item.totalPages == 0) {
        stringResource(R.string.downloads_status_starting)
    } else {
        pluralStringResource(
            id = R.plurals.downloads_status_progress,
            count = item.totalPages,
            formatArgs = arrayOf<Any>(item.downloadedPages, item.totalPages),
        )
    }
