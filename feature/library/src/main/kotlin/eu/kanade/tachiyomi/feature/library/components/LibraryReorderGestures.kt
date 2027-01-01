package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent

private const val DRAGGED_SCALE = 1.05f
private const val DRAGGED_ELEVATION = 8f
private const val AUTO_SCROLL_FRAMES_PER_EDGE = 4f
private val AutoScrollEdge = 64.dp

/**
 * A long press on an entry the [state] knows starts a drag; letting go sends the new order. The
 * drag takes every pointer change first, so the entry's click and the grid's scroll stay out. The
 * same press picks the entry when it lifts without a move; while entries are picked a long press only picks, with no
 * drag.
 */
internal fun Modifier.libraryReorderGestures(
    state: LibraryReorderState,
    onDrop: (LibraryEvent) -> Unit,
): Modifier =
    pointerInput(state, onDrop) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)

            state.isPressed = true

            try {
                val longPress = awaitLongPressOrCancellation(down.id)

                if (longPress != null && !state.isSelecting && state.start(longPress.position)) {
                    longPress.consume()

                    when (followDrag(state = state, press = longPress, slop = viewConfiguration.touchSlop)) {
                        LibraryDragEnd.DROPPED -> state.drop()?.let(onDrop)
                        LibraryDragEnd.HELD -> state.pick()?.let(onDrop)
                        LibraryDragEnd.CANCELED -> state.cancel()
                    }
                }
            } finally {
                state.isPressed = false
            }
        }
    }

/** Lifts the dragged entry above the others and keeps it under the finger. */
internal fun Modifier.libraryDraggedItem(
    state: LibraryReorderState,
    itemKey: Any,
    shape: Shape,
    color: Color,
): Modifier =
    if (!state.isDragged(itemKey)) {
        this
    } else {
        val lifted =
            zIndex(1f).graphicsLayer {
                val translation = state.translation(itemKey)

                translationX = translation.x
                translationY = translation.y
                scaleX = DRAGGED_SCALE
                scaleY = DRAGGED_SCALE
                shadowElevation = DRAGGED_ELEVATION * density
                this.shape = shape
            }

        lifted.background(color = color, shape = shape)
    }

/** Scrolls the grid while a dragged entry is held near its top or bottom edge. */
@Composable
internal fun LibraryReorderAutoScroll(
    state: LibraryReorderState,
    scroller: LibraryScroller,
) {
    val edge = with(LocalDensity.current) { AutoScrollEdge.toPx() }
    val maxSpeed = edge / AUTO_SCROLL_FRAMES_PER_EDGE
    val isNearEdge by remember(state, edge) {
        derivedStateOf { state.scrollSpeed(edge = edge, maxSpeed = maxSpeed) != 0f }
    }

    if (isNearEdge) {
        LaunchedEffect(state, edge) {
            while (true) {
                withFrameNanos {}

                val speed = state.scrollSpeed(edge = edge, maxSpeed = maxSpeed)

                if (speed != 0f) {
                    scroller.scrollBy(speed)
                    state.follow()
                }
            }
        }
    }
}

// The entry goes back to its place and is picked.
private fun LibraryReorderState.pick(): LibraryEvent? {
    val key = draggedKey

    cancel()

    return key?.let(LibraryEvent::EntrySelectionToggled)
}

// Follows the finger from [press]. Until it goes past the [slop] the entry stays in its place.
private suspend fun AwaitPointerEventScope.followDrag(
    state: LibraryReorderState,
    press: PointerInputChange,
    slop: Float,
): LibraryDragEnd {
    var isMoving = false

    while (true) {
        val change =
            awaitPointerEvent(PointerEventPass.Initial)
                .changes
                .firstOrNull { change -> change.id == press.id }
                ?: return LibraryDragEnd.CANCELED

        change.consume()

        if (!change.pressed) return if (isMoving) LibraryDragEnd.DROPPED else LibraryDragEnd.HELD

        isMoving = isMoving || (change.position - press.position).getDistance() > slop

        if (isMoving) state.move(change.position)
    }
}
