package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

private val DragElevation = 6.dp
private const val CREATE_KEY = "create"
private const val EMPTY_KEY = "empty"

/**
 * "Create new category" and then the categories in their order. Dragging a handle reorders them;
 * screen readers get Move up and Move down on each row instead.
 */
@Composable
internal fun CategoriesList(
    categories: CategoryRows,
    onAction: (CategoryAction) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val reorder = remember(listState) { CategoryReorderState(listState) }
    val order = remember(categories) { CategoryOrder(categories) }

    LazyColumn(modifier = modifier, state = listState, contentPadding = contentPadding) {
        item(key = CREATE_KEY) {
            CreateCategoryItem(
                onClick = { onAction(CategoryAction.Create) },
                modifier = Modifier.tachiCardRow(isFirst = true, isLast = order.rows.isEmpty()),
            )
        }

        if (order.rows.isEmpty()) {
            item(key = EMPTY_KEY) {
                EmptyState(title = stringResource(R.string.library_no_categories_yet))
            }
        }

        itemsIndexed(order.rows, key = { _, row -> row.id }) { index, row ->
            ReorderableCategoryItem(row = row, index = index, order = order, reorder = reorder, onAction = onAction)
        }
    }
}

@Composable
private fun LazyItemScope.ReorderableCategoryItem(
    row: CategoryRow,
    index: Int,
    order: CategoryOrder,
    reorder: CategoryReorderState,
    onAction: (CategoryAction) -> Unit,
) {
    // The drag outlives recompositions, so it reads the newest order and callback through these.
    val currentOrder by rememberUpdatedState(order)
    val currentOnAction by rememberUpdatedState(onAction)
    val reordered: (List<Long>?) -> Unit = { ids -> if (ids != null) currentOnAction(CategoryAction.Reorder(ids)) }
    val isDragged = reorder.draggedId == row.id
    val placement = if (isDragged) Modifier.dragged(reorder) else tachiRowMotion()
    val card = Modifier.tachiCardRow(isFirst = false, isLast = index == order.rows.lastIndex)
    val moveLabels = stringResource(UiR.string.ui_move_up) to stringResource(UiR.string.ui_move_down)

    Box(
        modifier =
            placement.moveActions(
                labels = moveLabels,
                up = order.rows.siblingIndex(index = index, step = -1),
                down = order.rows.siblingIndex(index = index, step = 1),
            ) { to -> reordered(order.move(index = index, to = to)) },
    ) {
        CategoryListItem(
            row = row,
            onEdit = { onAction(CategoryAction.Edit(row.id)) },
            onDelete = { onAction(CategoryAction.Delete(row.id)) },
            modifier = card,
            handleModifier =
                Modifier.categoryDrag(
                    id = row.id,
                    reorder = reorder,
                    onMove = { from, to -> currentOrder.trade(from = from, to = to) },
                    onEnd = { isDropped -> if (isDropped) reordered(currentOrder.drop()) else currentOrder.cancel() },
                ),
        )
    }
}

private fun Modifier.dragged(reorder: CategoryReorderState): Modifier =
    zIndex(1f).graphicsLayer {
        translationY = reorder.offset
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
