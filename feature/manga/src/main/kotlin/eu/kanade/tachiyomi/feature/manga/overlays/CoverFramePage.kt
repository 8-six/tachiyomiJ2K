package eu.kanade.tachiyomi.feature.manga.overlays

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiButtonPair
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiPairButton
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.COVER_FRAME_MAX_ZOOM
import eu.kanade.tachiyomi.feature.manga.state.COVER_FRAME_RATIO
import eu.kanade.tachiyomi.feature.manga.state.CoverFile
import eu.kanade.tachiyomi.feature.manga.state.CoverFrame
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.centeredFrame
import eu.kanade.tachiyomi.feature.manga.state.crop
import eu.kanade.tachiyomi.feature.manga.state.movedBy
import eu.kanade.tachiyomi.feature.manga.state.zoomedBy
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

const val COVER_FRAME_TAG = "cover_frame"

private const val STEP = 0.1f
private const val ZOOM_STEP = 1.25f
private const val PERCENT = 100
private const val OUTSIDE_ALPHA = 0.6f
private val FrameMargin = 24.dp
private val FrameLine = 3.dp

/** J2K's `CoverCropDialog` for a picked picture: framed, or used as it was picked. */
@Composable
internal fun PickedCoverFrame(
    file: CoverFile.Read,
    onEvent: (EntryEditEvent) -> Unit,
) {
    val scope = rememberCoroutineScope()

    CoverFrameLoader(
        model = file.bytes,
        onBack = { onEvent(EntryEditEvent.CoverFrameCancelled) },
        onUseWhole = { picture ->
            // The file itself is kept while it can be stored; a larger one is written again to fit.
            if (file.bytes.size <= WorkCustomCover.MAX_BYTES) {
                onEvent(EntryEditEvent.CoverUsedWhole)
            } else {
                scope.launch { onEvent(EntryEditEvent.CoverFramed(CoverPicture.whole(picture))) }
            }
        },
        onCrop = { bytes -> onEvent(EntryEditEvent.CoverFramed(bytes)) },
        // As J2K: a picture this can't show in the frame is used as it was picked.
        onUnreadable = { onEvent(EntryEditEvent.CoverUsedWhole) },
    )
}

/** Frames again the cover the sheet shows, [model]; used as it is, nothing changes. */
@Composable
internal fun ShownCoverFrame(
    model: Any?,
    onEvent: (EntryEditEvent) -> Unit,
    onClose: () -> Unit,
) {
    CoverFrameLoader(
        model = model,
        onBack = onClose,
        onUseWhole = { onClose() },
        onCrop = { bytes ->
            onEvent(EntryEditEvent.CoverFramed(bytes))
            onClose()
        },
        onUnreadable = {
            onEvent(EntryEditEvent.CoverNotRead)
            onClose()
        },
    )
}

@Composable
private fun CoverFrameLoader(
    model: Any?,
    onBack: () -> Unit,
    onUseWhole: (Bitmap) -> Unit,
    onCrop: (ByteArray) -> Unit,
    onUnreadable: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fail by rememberUpdatedState(onUnreadable)
    // The cover that opened the page, whatever loads behind it meanwhile.
    val source = remember { model }
    var picture by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(source) {
        val decoded = source?.let { CoverPicture.decode(context = context, source = it) }

        if (decoded == null) fail() else picture = decoded
    }

    CoverFramePage(
        picture = picture,
        onBack = onBack,
        onUseWhole = { picture?.let(onUseWhole) },
        onCrop = { shown, frame -> scope.launch { onCrop(CoverPicture.cropped(shown, frame.crop())) } },
    )
}

/**
 * The picture is moved and zoomed under a cover's 2:3 frame, and what is outside the frame is dimmed. A screen reader
 * gets an action for each move.
 */
@Composable
internal fun CoverFramePage(
    picture: Bitmap?,
    onBack: () -> Unit,
    onUseWhole: () -> Unit,
    onCrop: (picture: Bitmap, frame: CoverFrame) -> Unit,
    modifier: Modifier = Modifier,
) {
    var saved by rememberSaveable(stateSaver = CoverFrameSaver) { mutableStateOf<CoverFrame?>(null) }
    val frame = saved ?: picture?.let { shown -> centeredFrame(width = shown.width, height = shown.height) }

    BackHandler(onBack = onBack)

    Column(modifier = modifier.fillMaxHeight().navigationBarsPadding()) {
        TachiSheetHeader(
            title = stringResource(R.string.entry_cover_frame_title),
            edge = TachiTokens.ListHorizontalMargin,
            navigation = {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.entry_edit_back),
                    onClick = onBack,
                )
            },
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (picture == null || frame == null) {
                LoadingState()
            } else {
                FramedPicture(picture = picture, frame = frame, onChange = { saved = it })
            }
        }

        TachiButtonPair(
            other =
                TachiPairButton(
                    label = stringResource(R.string.entry_cover_frame_whole),
                    icon = painterResource(R.drawable.ic_photo_24dp),
                    isEnabled = picture != null,
                    onClick = onUseWhole,
                ),
            main =
                TachiPairButton(
                    label = stringResource(R.string.entry_cover_frame_crop),
                    icon = painterResource(R.drawable.ic_crop_24dp),
                    isEnabled = picture != null,
                    onClick = { if (picture != null && frame != null) onCrop(picture, frame) },
                ),
            modifier = Modifier.padding(scaled(12.dp)),
        )
    }
}

@Composable
private fun FramedPicture(
    picture: Bitmap,
    frame: CoverFrame,
    onChange: (CoverFrame) -> Unit,
) {
    val image = remember(picture) { picture.asImageBitmap() }
    val current by rememberUpdatedState(frame)
    val change by rememberUpdatedState(onChange)
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val outline = remember { Path() }

    val gestures =
        Modifier.pointerInput(picture) {
            detectTransformGestures { centroid, pan, factor, _ ->
                val window = frameWindow(area = size.toSize(), margin = FrameMargin.toPx())
                val zoomed =
                    current.zoomedBy(
                        factor = factor,
                        x = (centroid.x - window.left) / window.width,
                        y = (centroid.y - window.top) / window.height,
                    )

                // Zooms around the fingers, then moves with them.
                change(zoomed.movedBy(x = -pan.x / window.width, y = -pan.y / window.height))
            }
        }

    Canvas(
        modifier =
            Modifier
                .fillMaxSize()
                .clipToBounds()
                .testTag(COVER_FRAME_TAG)
                .frameSemantics(frame = frame, onChange = onChange)
                .then(gestures),
    ) {
        val window = frameWindow(area = size, margin = FrameMargin.toPx())
        val scale = window.width / frame.shownWidth

        drawImage(
            image = image,
            dstOffset =
                IntOffset(
                    x = (window.left - frame.left * scale).roundToInt(),
                    y = (window.top - frame.top * scale).roundToInt(),
                ),
            dstSize = IntSize(width = (frame.width * scale).roundToInt(), height = (frame.height * scale).roundToInt()),
        )

        outline.rewind()
        outline.addOutline(shape.createOutline(window.size, layoutDirection, this))
        outline.translate(window.topLeft)

        clipPath(path = outline, clipOp = ClipOp.Difference) {
            drawRect(color = colors.surfaceContainerLow, alpha = OUTSIDE_ALPHA)
        }

        drawPath(path = outline, color = colors.primary, style = Stroke(FrameLine.toPx()))
    }
}

// The largest 2:3 frame that leaves the picture in sight around it.
private fun frameWindow(
    area: Size,
    margin: Float,
): Rect {
    val room = Size(width = area.width - margin * 2, height = area.height - margin * 2)
    val width = minOf(a = room.width, b = room.height * COVER_FRAME_RATIO).coerceAtLeast(1f)

    return Rect(
        offset = Offset(x = (area.width - width) / 2, y = (area.height - width / COVER_FRAME_RATIO) / 2),
        size = Size(width = width, height = width / COVER_FRAME_RATIO),
    )
}

// Each move takes the frame that way over the picture, so its edge shows more of that side.
@Composable
private fun Modifier.frameSemantics(
    frame: CoverFrame,
    onChange: (CoverFrame) -> Unit,
): Modifier {
    val description = stringResource(R.string.entry_cover_frame_picture)
    val zoom = stringResource(R.string.entry_cover_frame_zoom, (frame.zoom * PERCENT).roundToInt())
    val moves =
        buildList {
            if (frame.hasMoreLeft) add(R.string.entry_cover_frame_left to frame.movedBy(x = -STEP))
            if (frame.hasMoreRight) add(R.string.entry_cover_frame_right to frame.movedBy(x = STEP))
            if (frame.hasMoreAbove) add(R.string.entry_cover_frame_up to frame.movedBy(y = -STEP))
            if (frame.hasMoreBelow) add(R.string.entry_cover_frame_down to frame.movedBy(y = STEP))
            if (frame.zoom > 1f) add(R.string.entry_cover_frame_zoom_out to frame.zoomedBy(1 / ZOOM_STEP))

            if (frame.zoom < COVER_FRAME_MAX_ZOOM) {
                add(R.string.entry_cover_frame_zoom_in to frame.zoomedBy(ZOOM_STEP))
            }
        }

    val actions =
        moves.map { (label, moved) ->
            CustomAccessibilityAction(stringResource(label)) {
                onChange(moved)
                true
            }
        }

    return semantics {
        contentDescription = description
        stateDescription = zoom
        customActions = actions
    }
}

private val CoverFrameSaver =
    listSaver<CoverFrame?, Any>(
        save = { frame -> frame?.run { listOf(width, height, zoom, left, top) }.orEmpty() },
        restore = { saved ->
            if (saved.isEmpty()) {
                null
            } else {
                CoverFrame(
                    width = saved[0] as Int,
                    height = saved[1] as Int,
                    zoom = saved[2] as Float,
                    left = saved[3] as Float,
                    top = saved[4] as Float,
                )
            }
        },
    )
