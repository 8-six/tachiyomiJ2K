package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import kotlin.math.abs
import kotlin.math.sign

private const val EDGE_ZONE = 1f / 3f

/** The margins around the page and the room of its number take taps and swipes as the page does, which has its own. */
@Composable
internal fun Modifier.tapsAroundPage(
    isMenuVisible: Boolean,
    onEvent: (NovelReaderEvent) -> Unit,
): Modifier {
    val isMenuShown by rememberUpdatedState(isMenuVisible)
    val currentOnEvent by rememberUpdatedState(onEvent)

    return pointerInput(Unit) {
        awaitEachGesture {
            val from = awaitFirstDown().position
            val moved = waitForUpOrCancellation()?.let { up -> up.position - from }

            if (moved != null) {
                val isSwipe = moved.getDistance() > viewConfiguration.touchSlop
                val tap = tapStep(x = from.x / size.width, isMenuVisible = isMenuShown)

                marginEvent(step = if (isSwipe) moved.swipeStep() else tap, isSwipe = isSwipe)?.let(currentOnEvent)
            }
        }
    }
}

// Forward for a swipe to the left, back for one to the right, 0 for one that goes up or down.
private fun Offset.swipeStep(): Int = if (abs(x) > abs(y)) -sign(x).toInt() else 0

private fun marginEvent(
    step: Int,
    isSwipe: Boolean,
): NovelReaderEvent? =
    when {
        step != 0 -> NovelReaderEvent.PageTurnRequested(isForward = step > 0)
        isSwipe -> null
        else -> NovelReaderEvent.MenuToggled
    }

/** The side thirds turn a page, unless the menu is open. */
internal fun tapStep(
    x: Float,
    isMenuVisible: Boolean,
): Int =
    when {
        isMenuVisible -> 0
        x < EDGE_ZONE -> -1
        x > 1f - EDGE_ZONE -> 1
        else -> 0
    }
