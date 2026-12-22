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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItem
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemStatus
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSectionKind
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent

/** A chapter of the queue: its name, its state or page progress, and its menu. */
@Composable
internal fun DownloadChapterRow(
    item: DownloadItem,
    kind: DownloadSectionKind,
    onEvent: (DownloadsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val actions = DownloadChapterAction.forSection(kind)

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.twoLineRowHeight)
                .padding(start = TachiTokens.ListHorizontalMargin, end = TachiTokens.Spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = item.chapterTitle,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            DownloadChapterStatus(item = item)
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
    modifier: Modifier = Modifier,
) {
    val isError = item.status == DownloadItemStatus.ERROR
    val text =
        when (item.status) {
            DownloadItemStatus.QUEUED -> stringResource(R.string.downloads_status_queued)
            DownloadItemStatus.DOWNLOADING -> progressText(item)
            DownloadItemStatus.ERROR -> item.error ?: stringResource(R.string.downloads_status_failed)
            DownloadItemStatus.DOWNLOADED -> stringResource(R.string.downloads_status_completed)
        }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        if (item.status == DownloadItemStatus.DOWNLOADING) {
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
