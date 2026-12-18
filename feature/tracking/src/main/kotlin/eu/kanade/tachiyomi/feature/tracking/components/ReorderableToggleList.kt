package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.track.metadata.OrderedSelection
import eu.kanade.tachiyomi.feature.tracking.R

const val ORDERED_SELECTION_ROW_TAG = "ordered_selection_row_"
const val ORDERED_SELECTION_HANDLE_TAG = "ordered_selection_handle_"

private val DragElevation = 6.dp

/**
 * J2K's reorderable list where each entry has a switch. Dragging a handle moves its row one place each time it passes
 * half a row; screen readers get Move up and Move down on each row instead. An entry can't be turned off when that
 * would leave fewer than [minEnabled] on.
 */
@Suppress("UnstableCollections") // The dialog builds the list and labels once per change.
@Composable
internal fun ReorderableToggleList(
    items: List<OrderedSelection.Item>,
    labels: Map<String, String>,
    minEnabled: Int,
    onChange: (List<OrderedSelection.Item>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val current by rememberUpdatedState(items)
    val currentOnChange by rememberUpdatedState(onChange)
    val drag = remember { ToggleListDrag() }
    val enabledCount = items.count { it.isEnabled }
    val moveLabels =
        stringResource(R.string.ordered_selection_move_up) to stringResource(R.string.ordered_selection_move_down)

    Column(modifier = modifier) {
        items.forEachIndexed { index, item ->
            key(item.key) {
                val move = { to: Int -> currentOnChange(current.moved(from = index, to = to)) }

                ToggleListRow(
                    item = item,
                    label = labels[item.key] ?: item.key,
                    onToggle =
                        { isOn: Boolean -> onChange(items.toggled(item.key, isOn)) }
                            .takeIf { !item.isEnabled || enabledCount > minEnabled },
                    handleModifier =
                        Modifier.dragHandle(item.key, drag) { by ->
                            val from = current.indexOfFirst { it.key == item.key }
                            val to = from + by

                            if (to in current.indices) currentOnChange(current.moved(from = from, to = to))
                        },
                    modifier =
                        Modifier
                            .dragged(isDragged = drag.key == item.key, drag = drag)
                            .moveActions(
                                labels = moveLabels,
                                index = index,
                                lastIndex = items.lastIndex,
                                onMove = move,
                            ),
                )
            }
        }
    }
}

// onToggle is null when the entry can't be turned off.
@Composable
private fun ToggleListRow(
    item: OrderedSelection.Item,
    label: String,
    onToggle: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    handleModifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .background(AlertDialogDefaults.containerColor)
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .testTag(ORDERED_SELECTION_ROW_TAG + item.key)
                .toggleable(
                    value = item.isEnabled,
                    enabled = onToggle != null,
                    role = Role.Switch,
                    onValueChange = { isOn -> onToggle?.invoke(isOn) },
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                handleModifier
                    .size(TachiTokens.TouchTarget)
                    .testTag(ORDERED_SELECTION_HANDLE_TAG + item.key),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_drag_handle_24dp),
                contentDescription = stringResource(R.string.ordered_selection_drag_handle),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Switch(checked = item.isEnabled, onCheckedChange = null, enabled = onToggle != null)
    }
}

/** The row being dragged, how far it moved since its last swap, and a row's height. */
@Stable
private class ToggleListDrag {
    var key by mutableStateOf<String?>(null)
    var offset by mutableFloatStateOf(0f)
    var rowHeight by mutableIntStateOf(0)

    /** Adds [delta] and returns how many places the row moves: one up (-1), one down (1) or none. */
    fun drag(delta: Float): Int {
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

    fun end() {
        key = null
        offset = 0f
    }
}

private fun Modifier.dragged(
    isDragged: Boolean,
    drag: ToggleListDrag,
): Modifier =
    onSizeChanged { drag.rowHeight = it.height }
        .zIndex(if (isDragged) 1f else 0f)
        .graphicsLayer {
            translationY = if (isDragged) drag.offset else 0f
            shadowElevation = if (isDragged) DragElevation.toPx() else 0f
        }

// A move past the list's ends is ignored by the caller; the row stays under the finger after a swap.
private fun Modifier.dragHandle(
    key: String,
    drag: ToggleListDrag,
    onMove: (Int) -> Unit,
): Modifier =
    pointerInput(key) {
        detectDragGestures(
            onDragStart = {
                drag.key = key
                drag.offset = 0f
            },
            onDrag = { change, amount ->
                change.consume()
                val by = drag.drag(amount.y)

                if (by != 0) onMove(by)
            },
            onDragEnd = drag::end,
            onDragCancel = drag::end,
        )
    }

// Screen readers move a row one place at a time; the first and last rows offer only the way they can go.
private fun Modifier.moveActions(
    labels: Pair<String, String>,
    index: Int,
    lastIndex: Int,
    onMove: (Int) -> Unit,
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

internal fun List<OrderedSelection.Item>.moved(
    from: Int,
    to: Int,
): List<OrderedSelection.Item> = toMutableList().apply { add(to, removeAt(from)) }

private fun List<OrderedSelection.Item>.toggled(
    key: String,
    isOn: Boolean,
): List<OrderedSelection.Item> = map { if (it.key == key) it.copy(isEnabled = isOn) else it }
