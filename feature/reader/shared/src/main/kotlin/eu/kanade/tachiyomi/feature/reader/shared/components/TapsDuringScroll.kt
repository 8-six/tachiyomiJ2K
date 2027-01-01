package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Reports the taps that land while [scrollable] still moves, as J2K's viewers do, so that fast readers lose none. A
 * Compose list or pager takes those for itself, to stop under the finger. [onTap] gets fractions of the viewer.
 */
@Composable
fun Modifier.tapsDuringScroll(
    scrollable: ScrollableState,
    onTap: (x: Float, y: Float) -> Unit,
): Modifier {
    val currentOnTap by rememberUpdatedState(onTap)

    return pointerInput(scrollable) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)

            if (scrollable.isScrollInProgress) {
                awaitTapUp(down)?.let { point -> currentOnTap(point.x / size.width, point.y / size.height) }
            }
        }
    }
}

// Where the finger left the screen, or null once it moved, stayed for a long press or got company.
private suspend fun AwaitPointerEventScope.awaitTapUp(down: PointerInputChange): Offset? =
    withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        var change: PointerInputChange? = down

        while (change?.pressed == true) {
            change =
                awaitPointerEvent(PointerEventPass.Initial)
                    .changes
                    .singleOrNull()
                    ?.takeIf { next -> (next.position - down.position).getDistance() <= viewConfiguration.touchSlop }
        }

        change?.position
    }
