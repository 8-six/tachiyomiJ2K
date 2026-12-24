package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.unit.dp

// How far a finger may wander and still be tapping: beyond the system's slop, which the sheet's drag starts at.
private val TapWander = 24.dp

/**
 * For a row of [tabs] equal tabs on a draggable sheet: a tap whose finger slides a little still picks its tab,
 * instead of pulling the sheet. A longer move drags as usual.
 */
@Composable
internal fun rememberShakyTaps(
    tabs: Int,
    onTap: (Int) -> Unit,
): Modifier {
    val tap by rememberUpdatedState(onTap)

    return Modifier.pointerInput(tabs) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)

            // A still tap is left to the tab itself.
            awaitSlidTap(down = down, wander = TapWander.toPx())?.let { lift ->
                lift.consume()

                val index = (down.position.x * tabs / size.width).toInt()

                tap(index.coerceIn(minimumValue = 0, maximumValue = tabs - 1))
            }
        }
    }
}

// The lift that ends a tap whose finger slid, but no farther than [wander]; null for a still tap or a drag. The
// slide is taken from the sheet and the tab as it happens.
private suspend fun AwaitPointerEventScope.awaitSlidTap(
    down: PointerInputChange,
    wander: Float,
): PointerInputChange? {
    var hasSlid = false
    var change: PointerInputChange?

    do {
        change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { found -> found.id == down.id }

        val isNear = change != null && (change.position - down.position).getDistance() <= wander

        if (isNear && change.pressed == true && change.positionChanged()) {
            change.consume()
            hasSlid = true
        }
    } while (isNear && change.pressed == true)

    val isLift = change != null && !change.pressed && (change.position - down.position).getDistance() <= wander

    return change.takeIf { isLift && hasSlid }
}
