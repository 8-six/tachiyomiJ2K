package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import eu.kanade.tachiyomi.core.ui.components.liftedCardShape
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.core.ui.R as UiR

private val DragElevation = 6.dp

/** Where the pointer drags a category to, and the order that comes of it. */
@Immutable
internal data class CategoryDrag(
    val order: CategoryOrder,
    val reorder: CategoryReorderState,
)

/**
 * The category at [index] of the panel's list. Dragging its handle reorders it; screen readers get Move up and Move
 * down instead. [content] draws the row with the drag's modifier on its handle.
 */
@Composable
internal fun LazyItemScope.ReorderableCategory(
    index: Int,
    drag: CategoryDrag,
    onReorder: (List<Long>) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (handleModifier: Modifier) -> Unit,
) {
    val (order, reorder) = drag.order to drag.reorder
    val row = order.rows[index]
    // The drag outlives recompositions, so it reads the newest order and callback through these.
    val currentOrder by rememberUpdatedState(order)
    val currentOnReorder by rememberUpdatedState(onReorder)
    val reordered: (List<Long>?) -> Unit = { ids -> if (ids != null) currentOnReorder(ids) }
    val isDragged = reorder.draggedId == row.id
    val placement = if (isDragged) Modifier.dragged(reorder = reorder, card = liftedCardShape()) else tachiRowMotion()
    val moveLabels = stringResource(UiR.string.ui_move_up) to stringResource(UiR.string.ui_move_down)

    Box(
        modifier =
            modifier.then(placement).moveActions(
                labels = moveLabels,
                up = order.rows.siblingIndex(index = index, step = -1),
                down = order.rows.siblingIndex(index = index, step = 1),
            ) { to -> reordered(order.move(index = index, to = to)) },
    ) {
        content(
            Modifier.categoryDrag(
                id = row.id,
                reorder = reorder,
                onMove = { from, to -> currentOrder.trade(from = from, to = to) },
                onEnd = { isDropped -> if (isDropped) reordered(currentOrder.drop()) else currentOrder.cancel() },
            ),
        )
    }
}

private fun Modifier.dragged(
    reorder: CategoryReorderState,
    card: Shape,
): Modifier =
    zIndex(1f).graphicsLayer {
        translationY = reorder.offset
        shape = card
        shadowElevation = DragElevation.toPx()
    }

// Screen readers move a category past one sibling at a time; a row offers only the ways it can go.
private fun Modifier.moveActions(
    labels: Pair<String, String>,
    up: Int?,
    down: Int?,
    onMove: (Int) -> Unit,
): Modifier =
    semantics {
        customActions =
            listOfNotNull(
                up?.let { to ->
                    CustomAccessibilityAction(labels.first) {
                        onMove(to)
                        true
                    }
                },
                down?.let { to ->
                    CustomAccessibilityAction(labels.second) {
                        onMove(to)
                        true
                    }
                },
            )
    }

// onEnd tells a drop from a cancelled drag.
private fun Modifier.categoryDrag(
    id: Long,
    reorder: CategoryReorderState,
    onMove: (from: Long, to: Long) -> Unit,
    onEnd: (Boolean) -> Unit,
): Modifier =
    pointerInput(id) {
        detectDragGestures(
            onDragStart = { reorder.start(id) },
            onDrag = { change, amount ->
                change.consume()
                reorder.drag(delta = amount.y, onMove = onMove)
            },
            onDragEnd = {
                reorder.end()
                onEnd(true)
            },
            onDragCancel = {
                reorder.end()
                onEnd(false)
            },
        )
    }
