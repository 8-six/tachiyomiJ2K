package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadAction
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadStatus

private val CircleSize = 28.dp
private val GlyphSize = 18.dp

/**
 * J2K's round download button on a chapter row: an outlined arrow to queue it, a greyed one or the progress ring to
 * cancel it, a filled check once it is saved and a warning to retry after a failure.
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

    TachiTooltip(label = label, modifier = modifier) {
        IconButton(
            onClick = {
                action?.let { onEvent(EntryChapterEvent.DownloadRequested(path = chapter.path, action = it)) }
            },
            enabled = action != null,
            modifier = Modifier.semantics { contentDescription = label },
        ) {
            Crossfade(targetState = status, label = "download") { shown ->
                DownloadGlyph(status = shown, progress = chapter.download?.progress ?: 0f)
            }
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
private fun DownloadGlyph(
    status: EntryDownloadStatus,
    progress: Float,
) {
    val colors = MaterialTheme.colorScheme
    val isFilled = status == EntryDownloadStatus.DOWNLOADED
    val container =
        when (status) {
            EntryDownloadStatus.DOWNLOADED -> Modifier.background(colors.primary, CircleShape)
            EntryDownloadStatus.NOT_DOWNLOADED -> Modifier.border(1.5.dp, colors.primary, CircleShape)
            EntryDownloadStatus.QUEUED -> Modifier.border(1.5.dp, colors.outlineVariant, CircleShape)
            EntryDownloadStatus.DOWNLOADING, EntryDownloadStatus.ERROR -> Modifier
        }

    val tint =
        when {
            isFilled -> colors.onPrimary
            status == EntryDownloadStatus.ERROR -> colors.error
            status == EntryDownloadStatus.QUEUED -> colors.outline
            else -> colors.primary
        }

    Box(modifier = Modifier.size(CircleSize).then(container), contentAlignment = Alignment.Center) {
        if (status == EntryDownloadStatus.DOWNLOADING) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(CircleSize),
                strokeWidth = 2.dp,
            )
        }

        when (status) {
            EntryDownloadStatus.DOWNLOADED -> {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(GlyphSize),
                )
            }

            EntryDownloadStatus.ERROR -> {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = tint)
            }

            EntryDownloadStatus.NOT_DOWNLOADED, EntryDownloadStatus.QUEUED, EntryDownloadStatus.DOWNLOADING -> {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_downward_24dp),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(GlyphSize),
                )
            }
        }
    }
}
