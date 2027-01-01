package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

private val DragElevation = 6.dp

/**
 * The drag on a row's handle in a lazy list: the row follows the finger and trades places with the row its middle
 * passes over, like J2K's drag handle. Rows may differ in height. [isRow] tells by its key what the list reorders from
 * the rest of it.
 */
@Stable
class LazyReorder(
    private val listState: LazyListState,
    private val isRow: (key: Any) -> Boolean,
) {
    var draggedKey by mutableStateOf<Any?>(null)
        private set

    private var start by mutableIntStateOf(0)
    private var travelled by mutableFloatStateOf(0f)

    // Where the dragged row was when it last traded places: until the list lays out the trade, its places are old ones.
    private var tradedIndex = NOT_TRADED

    /** How far the dragged row sits from its laid-out place. */
    internal val offset: Float
        get() {
            val current = listState.layoutInfo.visibleItemsInfo.firstOrNull { item -> item.key == draggedKey }

            return current?.let { item -> start + travelled - item.offset } ?: 0f
        }

    internal fun start(key: Any) {
        draggedKey = key
        val rows = listState.layoutInfo.visibleItemsInfo

        start = rows.firstOrNull { item -> item.key == key }?.offset ?: 0
        travelled = 0f
        tradedIndex = NOT_TRADED
    }

    /** Moves the dragged row by [delta]; [onMove] trades it with the row it now covers. */
    internal fun drag(
        delta: Float,
        onMove: (from: Any, to: Any) -> Unit,
    ) {
        val visible = listState.layoutInfo.visibleItemsInfo
        val current = visible.firstOrNull { item -> item.key == draggedKey } ?: return

        travelled += delta
        if (current.index == tradedIndex) return

        val middle = start + travelled + current.size / 2f
        val target =
            visible.firstOrNull { item ->
                isRow(item.key) &&
                    item.key != current.key &&
                    middle in item.offset.toFloat()..(item.offset + item.size).toFloat()
            }

        if (target != null) {
            tradedIndex = current.index
            keepPlace(from = current.index, to = target.index)
            onMove(current.key, target.key)
        }
    }

    /** The list follows its first visible row by key, so it would scroll along when that row trades places. */
    private fun keepPlace(
        from: Int,
        to: Int,
    ) {
        val first = listState.firstVisibleItemIndex

        if (first == from || first == to) {
            listState.requestScrollToItem(index = first, scrollOffset = listState.firstVisibleItemScrollOffset)
        }
    }

    internal fun end() {
        draggedKey = null
        travelled = 0f
    }

    private companion object {
        const val NOT_TRADED = -1
    }
}

/** Goes on the row that [reorder] drags, which follows the finger over the others as a lifted [card]. */
fun Modifier.lazyDraggedRow(
    reorder: LazyReorder,
    card: Shape,
): Modifier =
    zIndex(1f).graphicsLayer {
        translationY = reorder.offset
        shape = card
        shadowElevation = DragElevation.toPx()
    }

/**
 * Drags the row of [key] by its handle. [onMove] gets the keys of the rows that trade places, and [onEnd] tells a drop
 * from a cancelled drag.
 */
fun Modifier.lazyReorderHandle(
    key: Any,
    reorder: LazyReorder,
    onMove: (from: Any, to: Any) -> Unit,
    onEnd: (isDropped: Boolean) -> Unit,
): Modifier =
    pointerInput(key) {
        val end = { isDropped: Boolean ->
            reorder.end()
            onEnd(isDropped)
        }

        detectDragGestures(
            onDragStart = { reorder.start(key) },
            onDrag = { change, amount ->
                change.consume()
                reorder.drag(delta = amount.y, onMove = onMove)
            },
            onDragEnd = { end(true) },
            onDragCancel = { end(false) },
        )
    }
