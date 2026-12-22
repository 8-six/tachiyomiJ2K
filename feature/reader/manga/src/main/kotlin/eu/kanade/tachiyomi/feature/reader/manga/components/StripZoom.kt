package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.StripZoomState
import eu.kanade.tachiyomi.feature.reader.manga.state.StripZoomTarget
import kotlin.math.roundToInt

private val DefaultZoom = StripZoomTarget(scale = 1f, offsetX = 0f, offsetY = 0f)

/**
 * J2K's WebtoonFrame: taps, double tap zoom, pinch and the sideways pan of a zoomed strip, read in screen pixels
 * outside the scaled strip. A pinch is taken before the strip sees it, so the strip does not scroll while pinching;
 * a one finger drag still scrolls the strip and pans it sideways once past the touch slop.
 */
internal fun Modifier.stripZoomGestures(
    zoom: StripZoomState,
    isPinchEnabled: Boolean,
    onTap: (x: Float, y: Float) -> Unit,
    onDoubleTap: (x: Float, y: Float) -> Unit,
    onFling: (velocityX: Float) -> Unit,
): Modifier =
    pointerInput(zoom) {
        detectTapGestures(
            onDoubleTap = { offset -> onDoubleTap(offset.x, offset.y) },
            onTap = { offset -> onTap(offset.x / size.width, offset.y / size.height) },
        )
    }.pointerInput(zoom, isPinchEnabled) {
        val slop = viewConfiguration.touchSlop

        awaitEachGesture {
            val tracker = StripGestureTracker(zoom = zoom, isPinchEnabled = isPinchEnabled, slop = slop)

            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            zoom.cancelAnimation()

            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)

                tracker.onEvent(event)
            } while (event.changes.any { change -> change.pressed })

            if (tracker.isPanning) onFling(tracker.velocityX)
        }
    }

/**
 * Scales the strip around the screen center. Zoomed out, the strip is measured taller by 1 / scale and centered, as
 * J2K grows its recycler, so it still fills the screen. Only the layer reads the zoom while it changes, so a pinch
 * redraws the strip without composing it again.
 */
internal fun Modifier.stripZoomLayer(zoom: StripZoomState): Modifier =
    layout { measurable, constraints ->
        val layoutScale = zoom.layoutScale

        zoom.setViewport(width = constraints.maxWidth, height = constraints.maxHeight)

        if (layoutScale >= 1f || !constraints.hasBoundedHeight) {
            val placeable = measurable.measure(constraints)

            layout(width = placeable.width, height = placeable.height) { placeable.place(x = 0, y = 0) }
        } else {
            val height = (constraints.maxHeight / layoutScale).roundToInt()
            val placeable = measurable.measure(Constraints.fixed(width = constraints.maxWidth, height = height))

            layout(width = constraints.maxWidth, height = constraints.maxHeight) {
                placeable.place(x = 0, y = (constraints.maxHeight - height) / 2)
            }
        }
    }.graphicsLayer {
        scaleX = zoom.scale
        scaleY = zoom.scale
        translationX = zoom.offsetX
        translationY = zoom.offsetY
    }

/**
 * The parts of a zoomed strip above its first page and below its last are reached by panning once the strip cannot
 * scroll further, as J2K pans only at the first or last position. Deltas arrive in the strip's own, unscaled pixels.
 */
@Composable
internal fun rememberStripZoomScroll(zoom: StripZoomState): NestedScrollConnection =
    remember(zoom) {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val isTowardCenter = zoom.offsetY * available.y < 0f

                return if (zoom.isZoomedIn && isTowardCenter) {
                    Offset(x = 0f, y = zoom.panTowardCenter(available.y * zoom.scale) / zoom.scale)
                } else {
                    Offset.Zero
                }
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset =
                if (zoom.isZoomedIn && available.y != 0f) {
                    Offset(x = 0f, y = zoom.panBy(dx = 0f, dy = available.y * zoom.scale) / zoom.scale)
                } else {
                    Offset.Zero
                }
        }
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StripZoomOutEffect(
    zoom: StripZoomState,
    isEnabled: Boolean,
) {
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    LaunchedEffect(zoom, isEnabled) {
        zoom.isZoomOutEnabled = isEnabled

        // J2K springs back to the default zoom when zoom out is turned off while zoomed out.
        if (!isEnabled && zoom.scale < 1f) zoom.animateTo(target = DefaultZoom, spec = spec)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StripZoomBox(
    zoom: StripZoomState,
    settings: MangaReaderSettings,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val currentSpec by rememberUpdatedState(spec)
    val tapSpec = tween<Float>(durationMillis = settings.doubleTapMillis)
    val currentTapSpec by rememberUpdatedState(tapSpec)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val scope = rememberCoroutineScope()

    Box(
        modifier =
            modifier.fillMaxSize().ctrlWheelZoom(zoom) { factor, _, _ -> zoom.zoomBy(factor) }.stripZoomGestures(
                zoom = zoom,
                isPinchEnabled = !settings.isWebtoonPinchZoomDisabled,
                onTap = { x, y -> currentOnEvent(MangaReaderEvent.Tapped(x = x, y = y)) },
                onDoubleTap = { x, y ->
                    val target = zoom.doubleTapTarget(x = x, y = y)

                    zoom.launchAnimation(scope) { animateTo(target = target, spec = currentTapSpec) }
                },
                onFling = { velocityX ->
                    val target = zoom.flingTargetX(velocityX)

                    zoom.launchAnimation(scope) { animateOffsetX(target = target, spec = currentSpec) }
                },
            ),
    ) {
        content()
    }
}
