package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.zIndex
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryFilterItem
import eu.kanade.tachiyomi.feature.library.state.moved
import eu.kanade.tachiyomi.core.ui.R as UiR

/** J2K's reorder-filters dialog: every filter group in its current order, dragged into place. */
@Suppress("UnstableCollections") // The order comes from the library state and changes with it.
@Composable
internal fun LibraryFilterOrderDialog(
    order: List<LibraryFilterItem>,
    onConfirm: (List<LibraryFilterItem>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var items by remember(order) { mutableStateOf(order) }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = stringResource(R.string.library_reorder_filters)) },
        text = { FilterOrderList(items = items, onChange = { changed -> items = changed }) },
        confirmButton = {
            TachiTextButton(onClick = { onConfirm(items) }) {
                Text(text = stringResource(R.string.library_reorder))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) {
                Text(text = stringResource(UiR.string.ui_cancel))
            }
        },
    )
}

// As in J2K, a group moves by its handle at once or by the whole row after a long press; screen readers get Move up
// and Move down on each row.
@Suppress("UnstableCollections") // The order comes from the dialog's state and changes with it.
@Composable
private fun FilterOrderList(
    items: List<LibraryFilterItem>,
    onChange: (List<LibraryFilterItem>) -> Unit,
) {
    val current by rememberUpdatedState(items)
    val currentOnChange by rememberUpdatedState(onChange)
    val drag = remember { FilterDrag() }

    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        items.forEach { item ->
            key(item) {
                val step = { by: Int ->
                    val from = current.indexOf(item)
                    val isInside = from + by in current.indices

                    if (isInside) currentOnChange(current.moved(from = from, to = from + by))

                    isInside
                }

                FilterOrderRow(item = item, items = items, drag = drag, onStep = step)
            }
        }
    }
}

@Suppress("UnstableCollections") // The order comes from the dialog's state and changes with it.
@Composable
private fun FilterOrderRow(
    item: LibraryFilterItem,
    items: List<LibraryFilterItem>,
    drag: FilterDrag,
    onStep: (Int) -> Boolean,
) {
    val step by rememberUpdatedState(onStep)
    val index = items.indexOf(item)
    val moveUp = stringResource(UiR.string.ui_move_up)
    val moveDown = stringResource(UiR.string.ui_move_down)

    Row(
        modifier =
            Modifier
                .onSizeChanged { size -> drag.rowHeight = size.height }
                .zIndex(if (drag.item == item) 1f else 0f)
                .graphicsLayer { translationY = if (drag.item == item) drag.offset else 0f }
                .background(AlertDialogDefaults.containerColor)
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .filterDrag(item = item, drag = drag, isAfterLongPress = true) { by -> step(by) }
                .semantics(mergeDescendants = true) {
                    customActions =
                        listOfNotNull(
                            CustomAccessibilityAction(moveUp) {
                                step(-1)
                            }.takeIf { index > 0 },
                            CustomAccessibilityAction(moveDown) {
                                step(1)
                            }.takeIf { index < items.lastIndex },
                        )
                },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .filterDrag(item = item, drag = drag, isAfterLongPress = false) { by -> step(by) }
                    .size(TachiTokens.TouchTarget),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_drag_handle_24dp),
                contentDescription = stringResource(UiR.string.ui_drag_to_reorder),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = stringResource(item.labelRes()),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
    }
}

/** The group being dragged, how far it went since it last changed places, and a row's height. */
@Stable
private class FilterDrag {
    var item by mutableStateOf<LibraryFilterItem?>(null)
    var offset by mutableFloatStateOf(0f)
    var rowHeight = 0

    /** Adds [delta] and asks [onStep] for one place up (-1) or down (1); at either end the row stops there. */
    fun drag(
        delta: Float,
        onStep: (Int) -> Boolean,
    ) {
        offset += delta

        val half = rowHeight / 2f
        val by =
            when {
                rowHeight == 0 -> 0
                offset > half -> 1
                offset < -half -> -1
                else -> 0
            }

        if (by != 0) offset = if (onStep(by)) offset - by * rowHeight else by * half
    }

    fun end() {
        item = null
        offset = 0f
    }
}

private fun Modifier.filterDrag(
    item: LibraryFilterItem,
    drag: FilterDrag,
    isAfterLongPress: Boolean,
    onStep: (Int) -> Boolean,
): Modifier =
    pointerInput(item) {
        val start: (Offset) -> Unit = { drag.item = item }
        val move: (PointerInputChange, Offset) -> Unit = { change, amount ->
            change.consume()
            drag.drag(delta = amount.y, onStep = onStep)
        }

        if (isAfterLongPress) {
            detectDragGesturesAfterLongPress(
                onDragStart = start,
                onDrag = move,
                onDragEnd = drag::end,
                onDragCancel = drag::end,
            )
        } else {
            detectDragGestures(onDragStart = start, onDrag = move, onDragEnd = drag::end, onDragCancel = drag::end)
        }
    }

private fun LibraryFilterItem.labelRes(): Int =
    when (this) {
        LibraryFilterItem.UNREAD_PROGRESS -> R.string.library_filter_read_progress
        LibraryFilterItem.UNREAD -> R.string.library_filter_unread
        LibraryFilterItem.DOWNLOADED -> R.string.library_filter_downloaded
        LibraryFilterItem.COMPLETED -> R.string.library_filter_status
        LibraryFilterItem.SERIES_TYPE -> R.string.library_edit_series_type
        LibraryFilterItem.BOOKMARKED -> R.string.library_filter_bookmarked_title
        LibraryFilterItem.TRACKED -> R.string.library_filter_tracking
    }

@Preview(widthDp = 360)
@Composable
private fun FilterOrderDialogPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryFilterOrderDialog(
            order = LibraryFilterItem.DEFAULT_ORDER,
            onConfirm = {},
            onDismiss = {},
        )
    }
}
