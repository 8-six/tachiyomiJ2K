package eu.kanade.tachiyomi.feature.manga.screens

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiProgressRing
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadAction
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadStatus
import kotlinx.coroutines.delay

private const val SAVED_CHECK_MILLIS = 900L

private val CircleSize = 22.dp
private val GlyphSize = 14.dp
private val WarningSize = 20.dp
private val RingWidth = 1.25.dp

/**
 * J2K's round download button on a chapter row: an outlined arrow to queue it, a greyed one or the progress ring to
 * cancel it, a filled arrow once it is saved, with a check for a moment as it finishes, and a warning to retry after
 * a failure.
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
        TachiIconButton(
            onClick = {
                action?.let { onEvent(EntryChapterEvent.DownloadRequested(path = chapter.path, action = it)) }
            },
            enabled = action != null,
            modifier = Modifier.semantics { contentDescription = label },
        ) {
            FadingGlyph(
                shown = status to rememberJustSaved(status),
                progress = chapter.download?.progress ?: 0f,
            )
        }
    }
}

// The glyph, fading from one state to the next. Most rows never change while they are on screen, and a crossfade
// costs a row's composition a transition, so it is made at the first change, starting from what was on screen.
@Composable
private fun FadingGlyph(
    shown: Pair<EntryDownloadStatus, Boolean>,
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
private fun rememberJustSaved(status: EntryDownloadStatus): Boolean {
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
    previous: EntryDownloadStatus,
    status: EntryDownloadStatus,
): Boolean =
    status == EntryDownloadStatus.DOWNLOADED &&
        (previous == EntryDownloadStatus.QUEUED || previous == EntryDownloadStatus.DOWNLOADING)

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
    hasCheck: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val isFilled = status == EntryDownloadStatus.DOWNLOADED
    val container =
        when (status) {
            EntryDownloadStatus.DOWNLOADED -> Modifier.background(colors.primary, CircleShape)
            EntryDownloadStatus.NOT_DOWNLOADED -> Modifier.border(RingWidth, colors.primary, CircleShape)
            EntryDownloadStatus.QUEUED -> Modifier.border(RingWidth, colors.outlineVariant, CircleShape)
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
            TachiProgressRing(
                progress = { progress },
                modifier = Modifier.size(CircleSize),
                strokeWidth = 2.dp,
            )
        }

        when (status) {
            EntryDownloadStatus.ERROR -> {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(WarningSize),
                )
            }

            EntryDownloadStatus.NOT_DOWNLOADED,
            EntryDownloadStatus.QUEUED,
            EntryDownloadStatus.DOWNLOADING,
            EntryDownloadStatus.DOWNLOADED,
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
