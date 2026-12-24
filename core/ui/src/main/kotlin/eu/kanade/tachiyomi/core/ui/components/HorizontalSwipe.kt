package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs

private val SwipeDistance = 56.dp

/**
 * A sideways swipe, told as the step it takes along the layout: 1 towards the end, -1 towards the start. A null
 * [onSwipe] takes no gesture.
 */
@Composable
fun Modifier.horizontalSwipe(onSwipe: ((step: Int) -> Unit)?): Modifier {
    val current by rememberUpdatedState(onSwipe)
    val isRightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl

    if (onSwipe == null) return this

    return pointerInput(isRightToLeft) {
        var total = 0f

        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                if (abs(total) >= SwipeDistance.toPx()) {
                    val rightwards = if (total > 0) 1 else -1

                    current?.invoke(if (isRightToLeft) -rightwards else rightwards)
                }
            },
            onHorizontalDrag = { change, amount ->
                total += amount
                change.consume()
            },
        )
    }
}
