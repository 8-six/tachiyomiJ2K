package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.toSize

/**
 * How far a picture shown on its own is zoomed: its [scale] around the viewport's centre and its [offset] from
 * there, in pixels. The image never moves so far that an edge leaves a gap inside the viewport.
 */
@Immutable
data class ImageZoom(
    val scale: Float = 1f,
    val offset: Offset = Offset.Zero,
)

private const val MIN_SCALE = 1f
private const val MAX_SCALE = 5f
private const val DOUBLE_TAP_SCALE = 2.5f

/** After a pinch by [zoom] around [centroid] and a move by [pan], in a viewport of [size]. */
fun ImageZoom.transformed(
    centroid: Offset,
    pan: Offset,
    zoom: Float,
    size: Size,
): ImageZoom {
    val scaled = (scale * zoom).coerceIn(minimumValue = MIN_SCALE, maximumValue = MAX_SCALE)
    val fromCentre = centroid - size.center
    // The point under the fingers stays under them while the scale changes.
    val moved = fromCentre - (fromCentre - offset) * (scaled / scale) + pan

    return ImageZoom(scale = scaled, offset = moved.inside(scale = scaled, size = size))
}

/** A double tap at [at] zooms in on that point, or back out when already zoomed. */
fun ImageZoom.toggled(
    at: Offset,
    size: Size,
): ImageZoom =
    if (scale > MIN_SCALE) {
        ImageZoom()
    } else {
        ImageZoom(
            scale = DOUBLE_TAP_SCALE,
            offset = ((at - size.center) * (1f - DOUBLE_TAP_SCALE)).inside(scale = DOUBLE_TAP_SCALE, size = size),
        )
    }

private fun Offset.inside(
    scale: Float,
    size: Size,
): Offset {
    val maxX = (scale - 1f) * size.width / 2f
    val maxY = (scale - 1f) * size.height / 2f

    // Adding zero turns -0 into 0, so an image back in the centre equals one that never moved.
    return Offset(
        x = x.coerceIn(minimumValue = -maxX, maximumValue = maxX) + 0f,
        y = y.coerceIn(minimumValue = -maxY, maximumValue = maxY) + 0f,
    )
}

/** Pinch or double tap to zoom, drag to move while zoomed; [onTap] and [onLongPress] are the caller's own. */
fun Modifier.zoomable(
    zoom: MutableState<ImageZoom>,
    onTap: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
): Modifier =
    pointerInput(zoom, onTap, onLongPress) {
        detectTapGestures(
            onDoubleTap = { at -> zoom.value = zoom.value.toggled(at = at, size = size.toSize()) },
            onTap = onTap?.let { tap -> { _ -> tap() } },
            onLongPress = onLongPress?.let { press -> { _ -> press() } },
        )
    }.pointerInput(zoom) {
        detectTransformGestures { centroid, pan, change, _ ->
            zoom.value =
                zoom.value.transformed(centroid = centroid, pan = pan, zoom = change, size = size.toSize())
        }
    }.graphicsLayer {
        scaleX = zoom.value.scale
        scaleY = zoom.value.scale
        translationX = zoom.value.offset.x
        translationY = zoom.value.offset.y
    }
