package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

// Material's swipe to dismiss: how far a slow swipe must go, and how fast a flick counts however short.
private val SwipeThreshold = 56.dp
private val FlingThreshold = 125.dp

// Where the row is. Only [isAside] and [direction] are read in composition, and they change twice a swipe.
private class SwipePosition {
    var offset by mutableFloatStateOf(0f)
    var isAside by mutableStateOf(false)
    var direction by mutableStateOf(TachiSwipeDirection.START_TO_END)
    var isGone by mutableStateOf(false)
    var width = 0

    // How far a drag went to a side that has no action, while the row stayed in its place.
    var stopped = 0f

    fun dragBy(
        delta: Float,
        isStartToEndEnabled: Boolean,
        isEndToStartEnabled: Boolean,
    ) {
        val target = offset + delta
        val stop =
            target.coerceIn(
                minimumValue = if (isEndToStartEnabled) -width.toFloat() else 0f,
                maximumValue = if (isStartToEndEnabled) width.toFloat() else 0f,
            )

        stopped += target - stop
        moveTo(stop)
    }

    fun moveTo(value: Float) {
        offset = value
        isAside = value != 0f

        if (value != 0f) {
            direction = if (value > 0f) TachiSwipeDirection.START_TO_END else TachiSwipeDirection.END_TO_START
        }
    }

    fun isStopped(threshold: Float): Boolean = abs(stopped) >= threshold && offset == 0f

    // A flick goes to the next rest its way; a slow release goes on once past the threshold.
    fun target(
        velocity: Float,
        threshold: Float,
        fling: Float,
    ): Float {
        val isOnward = velocity.sign == offset.sign
        val isThrough = if (abs(velocity) >= fling) isOnward else abs(offset) >= threshold

        return if (offset != 0f && isThrough) offset.sign * width else 0f
    }
}

/**
 * A row that is swiped aside to run an action, costing a list no more than a box until a horizontal drag starts.
 * [background] is drawn under the row only while it is off its place, with how far it went as a share of its width.
 * The row then springs back when [isSpringingBack], and otherwise stays aside for its list to take it away. A swipe
 * has no spoken form: the caller names the same actions for screen readers.
 */
@Suppress("LongParameterList") // The action, what shows under the row and which swipes there are.
@Composable
fun TachiSwipeRow(
    onSwipe: (TachiSwipeDirection) -> Unit,
    background: @Composable BoxScope.(direction: TachiSwipeDirection, progress: () -> Float) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    isStartToEndEnabled: Boolean = true,
    isEndToStartEnabled: Boolean = true,
    isSpringingBack: Boolean = false,
    /** A swipe to the side that has no action, for the page behind; the row does not move. */
    onOtherSwipe: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val position = remember { SwipePosition() }
    val density = LocalDensity.current
    val currentOther by rememberUpdatedState(onOtherSwipe)
    val drag =
        rememberDraggableState { delta ->
            position.dragBy(
                delta = delta,
                isStartToEndEnabled = isStartToEndEnabled,
                isEndToStartEnabled = isEndToStartEnabled,
            )
        }

    val usual = LocalViewConfiguration.current

    CompositionLocalProvider(LocalViewConfiguration provides rememberSidewaysSlop()) {
        Box(
            modifier =
                modifier
                    .onSizeChanged { size -> position.width = size.width }
                    .draggable(
                        state = drag,
                        orientation = Orientation.Horizontal,
                        enabled = isEnabled && !position.isGone,
                        reverseDirection = LocalLayoutDirection.current == LayoutDirection.Rtl,
                        onDragStarted = { position.stopped = 0f },
                        onDragStopped = { velocity ->
                            val (threshold, fling) = with(density) { SwipeThreshold.toPx() to FlingThreshold.toPx() }
                            val target = position.target(velocity = velocity, threshold = threshold, fling = fling)
                            val pageDistance = with(density) { TachiPageSwipeDistance.toPx() }
                            val isOneSided = !isStartToEndEnabled || !isEndToStartEnabled

                            if (isOneSided && position.isStopped(pageDistance)) currentOther()

                            drag.release(
                                position = position,
                                target = target,
                                velocity = velocity,
                                isSpringingBack = isSpringingBack,
                                onSwipe = onSwipe,
                            )
                        },
                    ),
            propagateMinConstraints = true,
        ) {
            SwipeBackground(position = position, background = background)

            // The offset follows the reading direction, as the position does.
            Box(
                modifier = Modifier.offset { IntOffset(x = position.offset.roundToInt(), y = 0) },
                propagateMinConstraints = true,
            ) {
                CompositionLocalProvider(LocalViewConfiguration provides usual) { content() }
            }
        }
    }
}

@Composable
private fun BoxScope.SwipeBackground(
    position: SwipePosition,
    background: @Composable BoxScope.(direction: TachiSwipeDirection, progress: () -> Float) -> Unit,
) {
    if (!position.isAside) return

    Box(modifier = Modifier.matchParentSize()) {
        background(position.direction) {
            if (position.width == 0) 0f else abs(position.offset) / position.width
        }
    }
}

// The row goes where it was let go to; a swipe that got there runs, and the row comes back or is left to its list.
private suspend fun DraggableState.release(
    position: SwipePosition,
    target: Float,
    velocity: Float,
    isSpringingBack: Boolean,
    onSwipe: (TachiSwipeDirection) -> Unit,
) {
    settle(position = position, target = target, velocity = velocity)

    if (target == 0f) return

    position.isGone = !isSpringingBack
    onSwipe(position.direction)

    if (isSpringingBack) settle(position = position, target = 0f, velocity = 0f)
}

// Through the drag state, so a finger on the row takes it back from the spring.
private suspend fun DraggableState.settle(
    position: SwipePosition,
    target: Float,
    velocity: Float,
) {
    drag {
        animate(
            initialValue = position.offset,
            targetValue = target,
            initialVelocity = velocity,
            animationSpec = spring(),
        ) { value, _ -> position.moveTo(value) }
    }
}
