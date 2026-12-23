package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.library.state.LibraryCategorySwitcher
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import kotlin.math.abs

private val SwipeDistance = 56.dp

/**
 * A sideways swipe, told as the step it takes along the layout: 1 towards the end, -1 towards the start. A null
 * [onSwipe] takes no gesture.
 */
@Composable
internal fun Modifier.horizontalSwipe(onSwipe: ((step: Int) -> Unit)?): Modifier {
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

/** J2K with one category shown: the list swiped towards the start brings the next category in. */
internal fun LibraryCategorySwitcher.swipeAction(onEvent: (LibraryEvent) -> Unit): (Int) -> Unit =
    { step ->
        choices.getOrNull(current - step)?.let { choice -> onEvent(LibraryEvent.CategorySelected(choice.id)) }
    }

/**
 * J2K moves the category selector by dragging it: one place from [shownAt] towards the side it was dragged to. The
 * first drag also ends J2K's tip, even against the edge.
 */
internal fun LibraryDisplaySettings.moveSelectorAction(
    shownAt: Int,
    onEvent: (LibraryEvent) -> Unit,
): (Int) -> Unit =
    { step ->
        val gravity = (shownAt + step).coerceIn(minimumValue = 0, maximumValue = 2)

        if (gravity != shownAt || isHopperTipPending) {
            val moved = copy(hopperGravity = gravity, isHopperTipPending = false)

            onEvent(LibraryEvent.DisplaySettingsChanged(moved))
        }
    }
