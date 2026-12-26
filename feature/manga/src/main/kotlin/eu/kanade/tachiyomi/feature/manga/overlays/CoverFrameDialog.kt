package eu.kanade.tachiyomi.feature.manga.overlays

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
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

/**
 * J2K's `CoverCropDialog`: a picked picture is moved and zoomed inside a cover's 2:3 frame, or used whole. The buttons
 * under the frame do what the drag and the pinch do.
 */
@Composable
internal fun CoverFrameDialog(
    file: CoverFile.Read,
    onEvent: (EntryEditEvent) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val report by rememberUpdatedState(onEvent)
    var picture by remember(file) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(file) {
        val decoded = CoverPicture.decode(context = context, bytes = file.bytes)

        // As J2K: a picture this can't show in the frame is used as it was picked.
        if (decoded == null) report(EntryEditEvent.CoverUsedWhole) else picture = decoded
    }

    CoverFrameWindow(
        picture = picture,
        onCancel = { onEvent(EntryEditEvent.CoverFrameCancelled) },
        onUseWhole = {
            val shown = picture

            // The file itself is kept while it can be stored; a larger one is written again to fit.
            if (shown == null || file.bytes.size <= WorkCustomCover.MAX_BYTES) {
                report(EntryEditEvent.CoverUsedWhole)
            } else {
                scope.launch { report(EntryEditEvent.CoverFramed(CoverPicture.whole(shown))) }
            }
        },
        onCrop = { shown, frame ->
            scope.launch { report(EntryEditEvent.CoverFramed(CoverPicture.cropped(shown, frame.crop()))) }
        },
    )
}

@Composable
internal fun CoverFrameWindow(
    picture: Bitmap?,
    onCancel: () -> Unit,
    onUseWhole: () -> Unit,
    onCrop: (picture: Bitmap, frame: CoverFrame) -> Unit,
) {
    var saved by rememberSaveable(stateSaver = CoverFrameSaver) { mutableStateOf<CoverFrame?>(null) }
    val frame = saved ?: picture?.let { shown -> centeredFrame(width = shown.width, height = shown.height) }

    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.safeDrawingPadding().padding(scaled(16.dp)),
                verticalArrangement = Arrangement.spacedBy(scaled(8.dp)),
            ) {
                FrameHeader()
                FrameArea(
                    picture = picture,
                    frame = frame,
                    onChange = { saved = it },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )

                if (frame != null) FrameButtons(frame = frame, onChange = { saved = it })

                FrameActions(
                    isReady = picture != null,
                    onCancel = onCancel,
                    onUseWhole = onUseWhole,
                    onCrop = { if (picture != null && frame != null) onCrop(picture, frame) },
                )
            }
        }
    }
}

@Composable
private fun FrameActions(
    isReady: Boolean,
    onCancel: () -> Unit,
    onUseWhole: () -> Unit,
    onCrop: () -> Unit,
) = FlowRow(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(scaled(8.dp), Alignment.End),
    itemVerticalAlignment = Alignment.CenterVertically,
) {
    TachiTextButton(onClick = onCancel) { Text(stringResource(R.string.entry_edit_cancel)) }
    TachiTextButton(onClick = onUseWhole, enabled = isReady) { Text(stringResource(R.string.entry_cover_frame_whole)) }
    TachiFilledButton(onClick = onCrop, enabled = isReady) { Text(stringResource(R.string.entry_cover_frame_crop)) }
}

@Composable
private fun FrameHeader() =
    Column(verticalArrangement = Arrangement.spacedBy(scaled(4.dp))) {
        Text(stringResource(R.string.entry_cover_frame_title), style = MaterialTheme.typography.titleLarge)
        Text(
            text = stringResource(R.string.entry_cover_frame_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

@Composable
private fun FrameArea(
    picture: Bitmap?,
    frame: CoverFrame?,
    onChange: (CoverFrame) -> Unit,
    modifier: Modifier = Modifier,
) = Box(modifier = modifier, contentAlignment = Alignment.Center) {
    if (picture == null || frame == null) {
        LoadingState()
    } else {
        FramedPicture(picture = picture, frame = frame, onChange = onChange)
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
    val description = stringResource(R.string.entry_cover_frame_picture)
    val zoom = stringResource(R.string.entry_cover_frame_zoom, (frame.zoom * PERCENT).roundToInt())

    val gestures =
        Modifier.pointerInput(picture) {
            detectTransformGestures { centroid, pan, factor, _ ->
                val zoomed = current.zoomedBy(factor, x = centroid.x / size.width, y = centroid.y / size.height)

                // Zooms around the fingers, then moves with them.
                change(zoomed.movedBy(x = -pan.x / size.width, y = -pan.y / size.height))
            }
        }

    val labels =
        Modifier.semantics {
            contentDescription = description
            stateDescription = zoom
        }

    Canvas(
        modifier =
            Modifier
                .aspectRatio(COVER_FRAME_RATIO)
                .clipToBounds()
                .testTag(COVER_FRAME_TAG)
                .then(labels)
                .then(gestures)
                .border(width = 2.dp, color = MaterialTheme.colorScheme.primary),
    ) {
        val scale = size.width / frame.shownWidth

        drawImage(
            image = image,
            dstOffset = IntOffset(x = (-frame.left * scale).roundToInt(), y = (-frame.top * scale).roundToInt()),
            dstSize = IntSize(width = (frame.width * scale).roundToInt(), height = (frame.height * scale).roundToInt()),
        )
    }
}

// Each arrow moves the frame that way over the picture, so its edge shows more of that side.
@Composable
private fun FrameButtons(
    frame: CoverFrame,
    onChange: (CoverFrame) -> Unit,
) = Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
    val left = Icons.AutoMirrored.Filled.KeyboardArrowLeft
    val right = Icons.AutoMirrored.Filled.KeyboardArrowRight
    val minus = ImageVector.vectorResource(R.drawable.ic_remove_24dp)

    FrameButton(left, R.string.entry_cover_frame_left, frame.hasMoreLeft) { onChange(frame.movedBy(x = -STEP)) }
    FrameButton(right, R.string.entry_cover_frame_right, frame.hasMoreRight) { onChange(frame.movedBy(x = STEP)) }
    FrameButton(Icons.Filled.KeyboardArrowUp, R.string.entry_cover_frame_up, frame.hasMoreAbove) {
        onChange(frame.movedBy(y = -STEP))
    }

    FrameButton(Icons.Filled.KeyboardArrowDown, R.string.entry_cover_frame_down, frame.hasMoreBelow) {
        onChange(frame.movedBy(y = STEP))
    }

    FrameButton(minus, R.string.entry_cover_frame_zoom_out, frame.zoom > 1f) {
        onChange(frame.zoomedBy(1 / ZOOM_STEP))
    }

    FrameButton(Icons.Filled.Add, R.string.entry_cover_frame_zoom_in, frame.zoom < COVER_FRAME_MAX_ZOOM) {
        onChange(frame.zoomedBy(ZOOM_STEP))
    }
}

@Composable
private fun FrameButton(
    icon: ImageVector,
    label: Int,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    TachiIconButton(icon = icon, contentDescription = stringResource(label), onClick = onClick, enabled = isEnabled)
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
