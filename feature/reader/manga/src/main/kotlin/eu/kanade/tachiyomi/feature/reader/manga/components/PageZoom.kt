package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.splineBasedDecay
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.feature.reader.manga.state.PageZoomState
import kotlinx.coroutines.launch

/**
 * Pinch zoom, panning and double tap zoom for one paged item. A finger that moves toward a part of the page that is
 * hidden pans it, and any other is left to the pager, so swipes still turn pages. Single taps go to [onTap] as
 * fractions of the item, and long presses to [onLongPress], because this detector consumes them before the reader's
 * own handler.
 */
@Composable
internal fun Modifier.pageZoom(
    zoom: PageZoomState,
    doubleTapMillis: Int,
    onTap: (x: Float, y: Float) -> Unit,
    onLongPress: () -> Unit,
    onPinch: () -> Unit,
): Modifier {
    val scope = rememberCoroutineScope()
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnPinch by rememberUpdatedState(onPinch)
    val isStill = LocalReduceMotion.current
    val currentSpec by rememberUpdatedState(zoomSpec(millis = doubleTapMillis, isReduced = isStill))

    return pointerInput(zoom) {
        detectTapGestures(
            onLongPress = { currentOnLongPress() },
            onDoubleTap = { point -> scope.launch { zoom.animateDoubleTap(focus = point, spec = currentSpec) } },
            onTap = { point -> currentOnTap(point.x / size.width, point.y / size.height) },
        )
    }.pointerInput(zoom) {
        val slop = viewConfiguration.touchSlop
        val decay = splineBasedDecay<Offset>(this)

        awaitEachGesture {
            val tracker = PageGestureTracker(zoom = zoom, slop = slop, onPinch = { currentOnPinch() })

            awaitFirstDown(requireUnconsumed = false)
            scope.launch { zoom.stop() }

            do {
                val event = awaitPointerEvent()

                tracker.onEvent(event)
            } while (event.changes.any { change -> change.pressed })

            tracker.flingVelocity?.let { velocity -> scope.launch { zoom.fling(velocity = velocity, spec = decay) } }
        }
    }.graphicsLayer {
        scaleX = zoom.scale
        scaleY = zoom.scale
        translationX = zoom.offset.x
        translationY = zoom.offset.y
    }
}

internal fun zoomSpec(
    millis: Int,
    isReduced: Boolean,
): AnimationSpec<Float> = if (isReduced || millis <= 0) snap() else tween(durationMillis = millis)
