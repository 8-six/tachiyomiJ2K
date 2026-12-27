package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.R
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val SAVED_CHECK_MILLIS = 900L
private const val PERCENT = 100

private val CircleSize = 24.dp
private val GlyphSize = 14.dp
private val WarningSize = 20.dp
private val RingWidth = 1.25.dp

/**
 * J2K's round download button on a chapter row: an outlined arrow to download it, a greyed one or the progress ring
 * while it waits or downloads, a filled arrow once it is saved, with a check for a moment as it finishes, and a warning
 * after a failure. Downloading and retrying happen on tap; the other states open J2K's small menu first, so nothing is
 * cancelled or deleted by a stray tap.
 */
@Composable
fun ChapterDownloadButton(
    download: ChapterDownload,
    onAction: (ChapterDownloadAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isMenuShown by remember { mutableStateOf(false) }
    val label = downloadLabel(download)

    Box(modifier = modifier) {
        TachiTooltip(label = label) {
            TachiIconButton(
                onClick = {
                    val action = download.tapAction

                    if (action == null) isMenuShown = true else onAction(action)
                },
                modifier = Modifier.semantics { contentDescription = label },
            ) {
                FadingGlyph(
                    shown = download.status to rememberJustSaved(download.status),
                    progress = download.progress,
                )
            }
        }

        TachiDropdownMenu(expanded = isMenuShown, onDismissRequest = { isMenuShown = false }) {
            download.menuActions.forEach { action ->
                TachiMenuItem(
                    text = { Text(text = stringResource(action.label())) },
                    onClick = {
                        isMenuShown = false
                        onAction(action)
                    },
                )
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun downloadLabel(download: ChapterDownload): String =
    when (download.status) {
        ChapterDownloadStatus.NOT_DOWNLOADED -> {
            stringResource(R.string.ui_download)
        }

        ChapterDownloadStatus.QUEUED -> {
            stringResource(R.string.ui_download_queued)
        }

        ChapterDownloadStatus.DOWNLOADING -> {
            stringResource(R.string.ui_download_progress, (download.progress * PERCENT).roundToInt())
        }

        ChapterDownloadStatus.DOWNLOADED -> {
            stringResource(R.string.ui_downloaded)
        }

        ChapterDownloadStatus.ERROR -> {
            stringResource(R.string.ui_download_failed)
        }
    }

private fun ChapterDownloadAction.label(): Int =
    when (this) {
        ChapterDownloadAction.DOWNLOAD, ChapterDownloadAction.RETRY -> R.string.ui_download
        ChapterDownloadAction.START_NOW -> R.string.ui_download_start_now
        ChapterDownloadAction.CANCEL -> R.string.ui_download_cancel
        ChapterDownloadAction.DELETE -> R.string.ui_download_delete
    }

// The glyph, fading from one state to the next. Most rows never change while they are on screen, and a crossfade
// costs a row's composition a transition, so it is made at the first change, starting from what was on screen.
@Composable
private fun FadingGlyph(
    shown: Pair<ChapterDownloadStatus, Boolean>,
    progress: Float,
) {
    val first = remember { shown }
    var hasChanged by remember { mutableStateOf(false) }

    if (shown != first) hasChanged = true

    if (!hasChanged) {
        DownloadGlyph(status = first.first, progress = progress, hasCheck = first.second)

        return
    }

    val state = remember { MutableTransitionState(first) }

    state.targetState = shown

    rememberTransition(transitionState = state, label = "download").Crossfade { (status, hasCheck) ->
        DownloadGlyph(status = status, progress = progress, hasCheck = hasCheck)
    }
}

// True for a moment after the download ends while the row is on screen; a row that shows up saved says nothing.
@Composable
private fun rememberJustSaved(status: ChapterDownloadStatus): Boolean {
    var previous by remember { mutableStateOf(status) }
    var isJustSaved by remember { mutableStateOf(false) }

    LaunchedEffect(status) {
        val isFinished = isDownloadFinished(previous = previous, status = status)

        previous = status

        if (isFinished) {
            isJustSaved = true
            delay(SAVED_CHECK_MILLIS)
        }

        isJustSaved = false
    }

    return isJustSaved
}

// The first look at the disk also takes a row from "not downloaded" to "saved", and nothing was downloaded then.
internal fun isDownloadFinished(
    previous: ChapterDownloadStatus,
    status: ChapterDownloadStatus,
): Boolean =
    status == ChapterDownloadStatus.DOWNLOADED &&
        (previous == ChapterDownloadStatus.QUEUED || previous == ChapterDownloadStatus.DOWNLOADING)

@Composable
private fun DownloadGlyph(
    status: ChapterDownloadStatus,
    progress: Float,
    hasCheck: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val isFilled = status == ChapterDownloadStatus.DOWNLOADED
    val container =
        when (status) {
            ChapterDownloadStatus.DOWNLOADED -> Modifier.background(colors.primary, CircleShape)
            ChapterDownloadStatus.NOT_DOWNLOADED -> Modifier.border(RingWidth, colors.primary, CircleShape)
            ChapterDownloadStatus.QUEUED -> Modifier.border(RingWidth, colors.outlineVariant, CircleShape)
            ChapterDownloadStatus.DOWNLOADING, ChapterDownloadStatus.ERROR -> Modifier
        }

    val tint =
        when {
            isFilled -> colors.onPrimary
            status == ChapterDownloadStatus.ERROR -> colors.error
            status == ChapterDownloadStatus.QUEUED -> colors.outline
            else -> colors.primary
        }

    Box(modifier = Modifier.size(CircleSize).then(container), contentAlignment = Alignment.Center) {
        if (status == ChapterDownloadStatus.DOWNLOADING) {
            TachiProgressRing(
                progress = { progress },
                modifier = Modifier.size(CircleSize),
                strokeWidth = 2.dp,
            )
        }

        when (status) {
            ChapterDownloadStatus.ERROR -> {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(WarningSize),
                )
            }

            ChapterDownloadStatus.NOT_DOWNLOADED,
            ChapterDownloadStatus.QUEUED,
            ChapterDownloadStatus.DOWNLOADING,
            ChapterDownloadStatus.DOWNLOADED,
            -> {
                Icon(
                    painter =
                        if (hasCheck) {
                            rememberVectorPainter(Icons.Filled.Check)
                        } else {
                            painterResource(R.drawable.ic_arrow_downward_24dp)
                        },
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(GlyphSize),
                )
            }
        }
    }
}
