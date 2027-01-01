package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.ui.components.LazyReorder
import eu.kanade.tachiyomi.core.ui.components.lazyDraggedRow
import eu.kanade.tachiyomi.core.ui.components.lazyReorderHandle
import eu.kanade.tachiyomi.core.ui.components.liftedCardShape
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.core.ui.R as UiR

/** Where the pointer drags a category to, and the order that comes of it. */
@Immutable
internal data class CategoryDrag(
    val order: CategoryOrder,
    val reorder: LazyReorder,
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
    val isDragged = reorder.draggedKey == row.id
    val placement =
        if (isDragged) {
            Modifier.lazyDraggedRow(reorder = reorder, card = liftedCardShape())
        } else {
            tachiRowMotion()
        }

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
            Modifier.lazyReorderHandle(
                key = row.id,
                reorder = reorder,
                onMove = { from, to -> currentOrder.trade(from = from as Long, to = to as Long) },
                onEnd = { isDropped -> if (isDropped) reordered(currentOrder.drop()) else currentOrder.cancel() },
            ),
        )
    }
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
