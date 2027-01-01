package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val DragElevation = 6.dp

// How fast a row held at the list's edge scrolls it, and the longest step of one frame.
private const val EDGE_ROWS_PER_SECOND = 10f
private const val LONGEST_FRAME_SECONDS = 1 / 30f
private const val SECOND = 1_000_000_000f

// Fine enough that a row dropped far from its place does not jump over the last pixels.
private const val SETTLED_THRESHOLD = 0.001f

/** A [LazyReorder] for the rows of [listState] whose key passes [isRow]. */
@Composable
fun rememberLazyReorder(
    listState: LazyListState,
    isRow: (key: Any) -> Boolean,
): LazyReorder {
    val isReduced = LocalReduceMotion.current

    return remember(listState, isReduced) {
        LazyReorder(
            listState = listState,
            settling =
                if (isReduced) {
                    snap()
                } else {
                    spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = SETTLED_THRESHOLD)
                },
            isRow = isRow,
        )
    }
}

/**
 * The drag on a row's handle in a lazy list: the row follows the finger and trades places with the last row it covers
 * by half, like J2K's drag handle. Held at an edge it scrolls the list, and dropped it moves to its place by
 * [settling]. Rows may differ in height. [isRow] tells by its key what the list reorders from the rest of it.
 */
@Stable
class LazyReorder internal constructor(
    private val listState: LazyListState,
    private val settling: AnimationSpec<Float>,
    private val isRow: (key: Any) -> Boolean,
) {
    /** The row under the finger, or the dropped one until it reaches its place. */
    var draggedKey by mutableStateOf<Any?>(null)
        private set

    private var start by mutableIntStateOf(0)
    private var travelled by mutableFloatStateOf(0f)
    private var isHeld by mutableStateOf(false)
    private var isDropped = false
    private var job: Job? = null

    /** How much of the lift is left: all of it under the finger, and none once the dropped row is in its place. */
    internal var lift by mutableFloatStateOf(1f)
        private set

    /** How far the dragged row sits from its laid-out place. */
    internal val offset: Float
        get() = draggedRow()?.let { row -> (start + travelled - row.offset) * lift } ?: 0f

    private val listEnd: Int
        get() = with(listState.layoutInfo) { viewportEndOffset - afterContentPadding }

    /** Lifts the row of [key] in [scope], which ends with the row. */
    internal fun start(
        key: Any,
        scope: CoroutineScope,
        trades: ReorderTrades,
    ) {
        job?.cancel()
        draggedKey = key
        start = draggedRow()?.offset ?: 0
        travelled = 0f
        lift = 1f
        isHeld = true
        isDropped = false

        val started =
            scope.launch {
                try {
                    follow(trades)
                } finally {
                    trades.onEnd(isDropped)
                }

                animate(initialValue = 1f, targetValue = 0f, animationSpec = settling) { left, _ -> lift = left }
            }

        job = started
        started.invokeOnCompletion { if (job === started) draggedKey = null }
    }

    internal fun drag(delta: Float) {
        travelled += delta
    }

    internal fun end(isDropped: Boolean) {
        this.isDropped = isDropped
        isHeld = false
    }

    // Each frame starts from the list as the last one laid it out, so a trade never goes by old places. After the drop
    // it goes on until the row is where the finger left it.
    private suspend fun follow(trades: ReorderTrades) {
        var last = 0L

        do {
            snapshotFlow { !isHeld || edgePull() != 0f || target(trades) != null }.first { isDue -> isDue }

            val hasTraded =
                withFrameNanos { now ->
                    val seconds = ((now - last) / SECOND).coerceAtMost(LONGEST_FRAME_SECONDS)

                    last = now

                    if (isHeld) listState.dispatchRawDelta(edgePull() * seconds)

                    (isHeld || isDropped) && trade(trades)
                }
        } while (isHeld || hasTraded)
    }

    private fun trade(trades: ReorderTrades): Boolean {
        val current = draggedRow()
        val target = target(trades)

        if (current != null && target != null) {
            keepPlace(from = current.index, to = target.index)
            trades.onMove(current.key, target.key)
        }

        return target != null
    }

    // Past half of a row of any height, the trade can't be undone by the same place of the finger.
    private fun target(trades: ReorderTrades): LazyListItemInfo? {
        val current = draggedRow() ?: return null
        val top = start + travelled
        val bottom = top + current.size
        val rows = listState.layoutInfo.visibleItemsInfo.filter { item -> isRow(item.key) }

        return rows.lastOrNull { row ->
            row.index > current.index && bottom > row.middle && trades.canTrade(current.key, row.key)
        } ?: rows.firstOrNull { row ->
            row.index < current.index && top < row.middle && trades.canTrade(current.key, row.key)
        }
    }

    // Pixels a second, down (+) or up (-), while the row is held within half its height of that edge.
    private fun edgePull(): Float {
        val row = draggedRow() ?: return 0f
        val isDown = travelled > 0f
        val top = start + travelled
        val edge = row.size / 2f
        val depth = if (isDown) top + row.size + edge - listEnd else edge - top
        val speed =
            if (depth > 0f && roomToScroll(row, isDown) > 0) {
                (depth / edge).coerceAtMost(1f) * EDGE_ROWS_PER_SECOND * row.size
            } else {
                0f
            }

        return if (isDown) speed else -speed
    }

    // How far the list may scroll under the finger: none when its rows end there, and never so far that the place of
    // [row] leaves the screen.
    private fun roomToScroll(
        row: LazyListItemInfo,
        isDown: Boolean,
    ): Int {
        val shown = listState.layoutInfo.visibleItemsInfo

        return when {
            !isRow((if (isDown) shown.last() else shown.first()).key) -> 0
            isDown -> if (listState.canScrollForward) row.offset else 0
            else -> if (listState.canScrollBackward) listEnd - row.offset - row.size else 0
        }
    }

    // The list follows its first visible row by key, so it would scroll along when that row trades places.
    private fun keepPlace(
        from: Int,
        to: Int,
    ) {
        val first = listState.firstVisibleItemIndex

        if (first == from || first == to) {
            listState.requestScrollToItem(index = first, scrollOffset = listState.firstVisibleItemScrollOffset)
        }
    }

    private fun draggedRow(): LazyListItemInfo? =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { item -> item.key == draggedKey }
}

private val LazyListItemInfo.middle: Float
    get() = offset + size / 2f

/** Goes on the row that [reorder] drags, which follows the finger over the others as a lifted [card]. */
fun Modifier.lazyDraggedRow(
    reorder: LazyReorder,
    card: Shape,
): Modifier =
    zIndex(1f).graphicsLayer {
        translationY = reorder.offset
        shape = card
        shadowElevation = DragElevation.toPx() * reorder.lift
    }

/**
 * Drags the row of [key] by its handle. [onMove] gets the keys of the rows that trade places, of those that [canTrade]
 * lets, and [onEnd] tells a drop from a cancelled drag.
 */
fun Modifier.lazyReorderHandle(
    key: Any,
    reorder: LazyReorder,
    onMove: (from: Any, to: Any) -> Unit,
    onEnd: (isDropped: Boolean) -> Unit,
    canTrade: (from: Any, to: Any) -> Boolean = { _, _ -> true },
): Modifier =
    pointerInput(key1 = key, key2 = reorder) {
        val trades = ReorderTrades(canTrade = canTrade, onMove = onMove, onEnd = onEnd)

        coroutineScope {
            awaitEachGesture {
                awaitDrag(
                    onStart = { reorder.start(key = key, scope = this@coroutineScope, trades = trades) },
                    onDrag = reorder::drag,
                    onEnd = reorder::end,
                )
            }
        }
    }

// As detectDragGestures, but the way from the last move to where the finger lifts counts too.
private suspend fun AwaitPointerEventScope.awaitDrag(
    onStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onEnd: (isDropped: Boolean) -> Unit,
) {
    val down = awaitFirstDown(requireUnconsumed = false)
    var pastSlop = 0f
    val first =
        awaitTouchSlopOrCancellation(down.id) { change, over ->
            change.consume()
            pastSlop = over.y
        } ?: return

    onStart()
    onDrag(pastSlop)

    val isLifted =
        drag(first.id) { change ->
            onDrag(change.positionChange().y)
            change.consume()
        }

    if (isLifted) {
        currentEvent.changes
            .firstOrNull { change -> change.changedToUpIgnoreConsumed() }
            ?.let { change ->
                onDrag(change.positionChangeIgnoreConsumed().y)
                change.consume()
            }
    }

    onEnd(isLifted)
}
