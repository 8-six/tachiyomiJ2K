package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.Animatable
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.launch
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
 * after a failure. Each state moves into the next: the outline gives way to the ring, and the circle fills from within.
 * Downloading and retrying happen on tap; the other states open J2K's small menu first, so nothing is cancelled or
 * deleted by a stray tap.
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
                DownloadGlyph(download = download, hasCheck = rememberJustSaved(download.status))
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

// The glyph, moving from one state to the next. Most rows never change while they are on screen and its animations cost
// each a composition, so they start at the first change, from what was on screen.
@Composable
private fun DownloadGlyph(
    download: ChapterDownload,
    hasCheck: Boolean,
) {
    val look = downloadLook(download)
    val first = remember { look }
    var hasChanged by remember { mutableStateOf(false) }

    if (look != first) hasChanged = true

    if (hasChanged) {
        MovingGlyph(from = first, to = look, sign = download.status.sign(hasCheck))
    } else {
        GlyphFrame(look = { look }, progress = { look.progress }, sign = download.status.sign(hasCheck))
    }
}

@Composable
private fun MovingGlyph(
    from: DownloadGlyphLook,
    to: DownloadGlyphLook,
    sign: DownloadSign,
) {
    val motion = MaterialTheme.motionScheme
    val outline = remember { Animatable(from.outline) }
    val tint = remember { Animatable(from.tint) }
    val fill = remember { Animatable(from.fill) }
    val ring = remember { Animatable(from.ring) }
    // A ring that fades out keeps what it showed, so a cancelled download does not run back.
    var kept by remember { mutableFloatStateOf(from.progress) }
    val progress = rememberSteadyProgress(progress = kept, start = from.progress)
    val color = motion.defaultEffectsSpec<Color>()
    val amount = motion.defaultEffectsSpec<Float>()

    SideEffect { if (to.ring > 0f || to.progress > 0f) kept = to.progress }

    // Each page that ends leaves the rest of the glyph alone.
    LaunchedEffect(to.copy(progress = 0f)) {
        launch { outline.animateTo(targetValue = to.outline, animationSpec = color) }
        launch { tint.animateTo(targetValue = to.tint, animationSpec = color) }
        launch { fill.animateTo(targetValue = to.fill, animationSpec = amount) }
        launch { ring.animateTo(targetValue = to.ring, animationSpec = amount) }
    }

    GlyphFrame(
        look = {
            DownloadGlyphLook(
                outline = outline.value,
                tint = tint.value,
                fill = fill.value,
                ring = ring.value,
                progress = kept,
            )
        },
        progress = progress,
        sign = sign,
    )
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

private enum class DownloadSign { ARROW, CHECK, WARNING }

private fun ChapterDownloadStatus.sign(hasCheck: Boolean): DownloadSign =
    when {
        this == ChapterDownloadStatus.ERROR -> DownloadSign.WARNING
        hasCheck -> DownloadSign.CHECK
        else -> DownloadSign.ARROW
    }

@Composable
@ReadOnlyComposable
private fun downloadLook(download: ChapterDownload): DownloadGlyphLook {
    val colors = MaterialTheme.colorScheme
    val idle =
        DownloadGlyphLook(
            outline = Color.Transparent,
            tint = colors.primary,
            fill = 0f,
            ring = 0f,
            progress = 0f,
        )

    return when (download.status) {
        ChapterDownloadStatus.NOT_DOWNLOADED -> idle.copy(outline = colors.primary)

        ChapterDownloadStatus.QUEUED -> idle.copy(outline = colors.outlineVariant, tint = colors.outline)

        ChapterDownloadStatus.DOWNLOADING -> idle.copy(ring = 1f, progress = download.progress)

        // The ring closes while the circle fills.
        ChapterDownloadStatus.DOWNLOADED -> idle.copy(tint = colors.onPrimary, fill = 1f, progress = 1f)

        ChapterDownloadStatus.ERROR -> idle.copy(tint = colors.error)
    }
}

@Composable
private fun GlyphFrame(
    look: () -> DownloadGlyphLook,
    progress: () -> Float,
    sign: DownloadSign,
) {
    val filling = MaterialTheme.colorScheme.primary
    val current by rememberUpdatedState(look)
    val isRingShown by remember { derivedStateOf { current().ring > 0f } }

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier.size(CircleSize).drawBehind {
                val width = RingWidth.toPx()
                val radius = size.minDimension / 2

                drawCircle(
                    color = look().outline,
                    radius = radius - width / 2,
                    style = Stroke(width = width),
                )
                drawCircle(color = filling, radius = radius * look().fill)
            },
    ) {
        if (isRingShown) {
            TachiProgressRing(
                progress = progress,
                modifier = Modifier.size(CircleSize).graphicsLayer { alpha = look().ring },
                strokeWidth = 2.dp,
            )
        }

        TachiSwap(target = sign) { shown ->
            Icon(
                painter =
                    when (shown) {
                        DownloadSign.ARROW -> painterResource(R.drawable.ic_arrow_downward_24dp)
                        DownloadSign.CHECK -> rememberVectorPainter(Icons.Filled.Check)
                        DownloadSign.WARNING -> rememberVectorPainter(Icons.Filled.Warning)
                    },
                contentDescription = null,
                tint = { look().tint },
                modifier = Modifier.size(if (shown == DownloadSign.WARNING) WarningSize else GlyphSize),
            )
        }
    }
}
