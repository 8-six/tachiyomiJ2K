package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadAction
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadStatus

private val IconSize = 24.dp

/**
 * J2K's trailing download button on a chapter row: a download arrow to queue it, the progress ring or the queue arrow
 * to cancel it, a check once it is saved and a retry after a failure.
 */
@Composable
internal fun ChapterDownloadIcon(
    chapter: EntryChapterRow,
    onEvent: (EntryChapterEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = chapter.download?.status ?: EntryDownloadStatus.NOT_DOWNLOADED
    val action = status.rowAction()
    val label = stringResource(action?.label() ?: R.string.entry_downloaded)

    if (action == null) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = modifier.size(IconSize),
        )
    } else {
        IconButton(
            onClick = { onEvent(EntryChapterEvent.DownloadRequested(path = chapter.path, action = action)) },
            modifier = modifier,
        ) {
            ActionGlyph(status = status, progress = chapter.download?.progress ?: 0f, label = label)
        }
    }
}

// What a tap on the button does for each state; a saved chapter has no action.
private fun EntryDownloadStatus.rowAction(): EntryDownloadAction? =
    when (this) {
        EntryDownloadStatus.NOT_DOWNLOADED -> EntryDownloadAction.DOWNLOAD
        EntryDownloadStatus.QUEUED, EntryDownloadStatus.DOWNLOADING -> EntryDownloadAction.CANCEL
        EntryDownloadStatus.ERROR -> EntryDownloadAction.RETRY
        EntryDownloadStatus.DOWNLOADED -> null
    }

@Composable
private fun ActionGlyph(
    status: EntryDownloadStatus,
    progress: Float,
    label: String,
) {
    val tint =
        if (status == EntryDownloadStatus.NOT_DOWNLOADED) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.primary
        }

    when (status) {
        EntryDownloadStatus.DOWNLOADING -> {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(IconSize).semantics { contentDescription = label },
                strokeWidth = 2.dp,
            )
        }

        EntryDownloadStatus.ERROR -> {
            Icon(imageVector = Icons.Filled.Warning, contentDescription = label, tint = tint)
        }

        EntryDownloadStatus.NOT_DOWNLOADED, EntryDownloadStatus.QUEUED, EntryDownloadStatus.DOWNLOADED -> {
            Icon(painter = painterResource(R.drawable.ic_file_download_24dp), contentDescription = label, tint = tint)
        }
    }
}
