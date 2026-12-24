package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

private val DragElevation = 6.dp

/** The row of a short list that is being dragged, how far it moved since its last swap, and a row's height. */
@Stable
class ReorderDrag {
    var key by mutableStateOf<Any?>(null)
        private set
    internal var offset by mutableFloatStateOf(0f)
        private set
    internal var rowHeight by mutableIntStateOf(0)

    internal fun start(row: Any) {
        key = row
        offset = 0f
    }

    /** Adds [delta] and returns how many places the row moves: one up (-1), one down (1) or none. */
    internal fun drag(delta: Float): Int {
        offset += delta
        val half = rowHeight / 2f
        val by =
            when {
                rowHeight == 0 -> 0
                offset > half -> 1
                offset < -half -> -1
                else -> 0
            }

        offset -= by * rowHeight

        return by
    }

    internal fun end() {
        key = null
        offset = 0f
    }
}

/** Goes on each row of the list that [drag] reorders: the dragged one follows the finger over the others. */
fun Modifier.reorderedRow(
    key: Any,
    drag: ReorderDrag,
    elevation: Dp = DragElevation,
): Modifier =
    onSizeChanged { size -> drag.rowHeight = size.height }
        .zIndex(if (drag.key == key) 1f else 0f)
        .graphicsLayer {
            val isDragged = drag.key == key

            translationY = if (isDragged) drag.offset else 0f
            shadowElevation = if (isDragged) elevation.toPx() else 0f
        }

/**
 * Drags the row of [key] by its handle. [onMove] is called with one place up (-1) or down (1) each time it passes half
 * a row; a move past the list's ends is for the caller to ignore. [onEnd] is called once the finger lifts.
 */
fun Modifier.reorderHandle(
    key: Any,
    drag: ReorderDrag,
    onEnd: () -> Unit = {},
    onMove: (by: Int) -> Unit,
): Modifier =
    pointerInput(key) {
        val end = {
            drag.end()
            onEnd()
        }

        detectDragGestures(
            onDragStart = { drag.start(key) },
            onDrag = { change, amount ->
                change.consume()
                val by = drag.drag(amount.y)

                if (by != 0) onMove(by)
            },
            onDragEnd = end,
            onDragCancel = end,
        )
    }

/**
 * Lets a screen reader move a row one place at a time, under the [labels] for up and down; the first and last rows
 * offer only the way they can go. [onMove] gets the row's new place.
 */
fun Modifier.reorderActions(
    labels: Pair<String, String>,
    index: Int,
    lastIndex: Int,
    onMove: (to: Int) -> Unit,
): Modifier =
    semantics {
        customActions =
            listOfNotNull(
                CustomAccessibilityAction(labels.first) {
                    onMove(index - 1)
                    true
                }.takeIf { index > 0 },
                CustomAccessibilityAction(labels.second) {
                    onMove(index + 1)
                    true
                }.takeIf { index < lastIndex },
            )
    }
