package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sign

/** How far a swipe goes to leave the page: J2K asks for about as much, and the arc of a thumb that scrolls is less. */
val TachiPageSwipeDistance = 96.dp

private val SwipeDistance = 56.dp
private val TakenBackVelocity = 100.dp

/**
 * A sideways swipe of at least [distance], told as the step it takes along the layout: 1 towards the end, -1 towards
 * the start. It must be [isSideways] both where it starts and where it ends, so a scroll that drifts is none, and a
 * finger that turns back takes it back. A null [onSwipe] takes no gesture.
 */
@Composable
fun Modifier.horizontalSwipe(
    distance: Dp = SwipeDistance,
    onSwipe: ((step: Int) -> Unit)?,
): Modifier {
    val current by rememberUpdatedState(onSwipe)
    val isRightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl

    if (onSwipe == null) return this

    return pointerInput(isRightToLeft, distance) {
        awaitEachGesture {
            val moved = awaitSwipe(distance.toPx())

            if (moved != 0f) {
                val rightwards = if (moved > 0f) 1 else -1

                current?.invoke(if (isRightToLeft) -rightwards else rightwards)
            }
        }
    }
}

// How far sideways the next gesture went, or 0 when it is no swipe.
private suspend fun AwaitPointerEventScope.awaitSwipe(distance: Float): Float {
    val down = awaitFirstDown(requireUnconsumed = false)
    val start = awaitSidewaysStart(down) ?: return 0f
    val tracker = VelocityTracker()
    var moved = start.position - down.position

    start.consume()

    val isLifted =
        horizontalDrag(start.id) { change ->
            tracker.addPointerInputChange(change)
            moved = change.position - down.position
            change.consume()
        }

    val velocity = tracker.calculateVelocity().x
    val isTakenBack = velocity.sign != moved.x.sign && abs(velocity) > TakenBackVelocity.toPx()
    val isFar = abs(moved.x) >= distance && moved.isSideways()

    return if (isLifted && isFar && !isTakenBack) moved.x else 0f
}

// The change that makes the gesture a sideways one, or null once the list takes it or the finger lifts.
private suspend fun AwaitPointerEventScope.awaitSidewaysStart(down: PointerInputChange): PointerInputChange? {
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { change -> change.id == down.id }

        if (change == null || change.isConsumed || !change.pressed) return null

        val moved = change.position - down.position

        if (abs(moved.x) > viewConfiguration.touchSlop && moved.isSideways()) return change
    }
}

// Within about 27 degrees of level.
private fun Offset.isSideways(): Boolean = abs(x) >= abs(y) * 2
