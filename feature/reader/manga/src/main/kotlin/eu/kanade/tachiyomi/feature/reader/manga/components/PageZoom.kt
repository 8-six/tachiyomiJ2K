package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import eu.kanade.tachiyomi.feature.reader.manga.state.PageZoomState
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Pinch zoom, panning while zoomed and double tap zoom for one paged item. One finger on an unzoomed page, or a pan
 * that hits the page edge, is left to the pager so swipes still turn pages. Single taps go to [onTap] as fractions of
 * the item, and long presses to [onLongPress], because this detector consumes them before the reader's own handler.
 */
@Composable
internal fun Modifier.pageZoom(
    zoom: PageZoomState,
    doubleTapMillis: Int,
    onTap: (x: Float, y: Float) -> Unit,
    onLongPress: () -> Unit,
): Modifier {
    val scope = rememberCoroutineScope()
    val currentMillis by rememberUpdatedState(doubleTapMillis)

    return pointerInput(zoom) {
        detectTapGestures(
            onLongPress = { onLongPress() },
            onDoubleTap = { offset ->
                scope.launch {
                    zoom.animateToggle(
                        x = offset.x,
                        y = offset.y,
                        width = size.width.toFloat(),
                        height = size.height.toFloat(),
                        durationMillis = currentMillis,
                    )
                }
            },
            onTap = { offset -> onTap(offset.x / size.width, offset.y / size.height) },
        )
    }.pointerInput(zoom) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)

            do {
                val event = awaitPointerEvent()

                zoom.track(event = event, width = size.width.toFloat(), height = size.height.toFloat())
            } while (event.changes.any { change -> change.pressed })
        }
    }.graphicsLayer {
        scaleX = zoom.scale
        scaleY = zoom.scale
        translationX = zoom.offsetX
        translationY = zoom.offsetY
    }
}

private fun PageZoomState.track(
    event: PointerEvent,
    width: Float,
    height: Float,
) {
    val isPinch = event.changes.count { change -> change.pressed } > 1

    if (isPinch) zoomBy(factor = event.calculateZoom(), width = width, height = height)

    if (isPinch || isZoomed) {
        val pan = event.calculatePan()
        val moved = panBy(dx = pan.x, dy = pan.y, width = width, height = height)
        val isAtEdge = !isPinch && abs(moved) < abs(pan.x) / 2f

        if (!isAtEdge) {
            event.changes.filter { change -> change.positionChanged() }.forEach { change ->
                change.consume()
            }
        }
    }
}
