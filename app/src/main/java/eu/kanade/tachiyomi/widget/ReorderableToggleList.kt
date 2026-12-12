package eu.kanade.tachiyomi.widget

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import eu.kanade.tachiyomi.R

// 8SIX -->

/**
 * A priority list: rows move by long-pressing and dragging (or with the accessibility actions), and each can be
 * turned off. The lists are short, so a plain column is used and a row swaps with its neighbour once dragged past
 * half of its height.
 *
 * @param keys the entries in order, changed in place.
 * @param off the entries that are turned off, changed in place.
 * @param minEnabled how many entries must stay on; their toggles are disabled at that count.
 * @param switches show switches (settings) instead of checkboxes (lists of things to show).
 */
@Composable
fun ReorderableToggleList(
    keys: MutableList<String>,
    off: MutableList<String>,
    label: (String) -> String,
    summary: @Composable (String) -> String? = { null },
    minEnabled: Int = 1,
    switches: Boolean = false,
    numbered: Boolean = true,
    onMoved: () -> Unit = {},
) {
    var dragging by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var rowHeight by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    fun move(
        from: Int,
        to: Int,
    ) {
        if (from == to || to !in keys.indices) return
        keys.add(to, keys.removeAt(from))
        onMoved()
    }

    Column {
        keys.forEachIndexed { index, name ->
            // Keyed by name so a row keeps its drag gesture while it moves through the list
            key(name) {
                val isDragging = dragging == name
                val on = name !in off
                val canToggle = !on || keys.count { it !in off } > minEnabled
                val toggle = { checked: Boolean ->
                    if (checked) off.remove(name) else off.add(name)
                    Unit
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffset else 0f
                                shadowElevation = if (isDragging) 8f else 0f
                            }.onSizeChanged { rowHeight = it.height }
                            .semantics {
                                customActions =
                                    listOf(
                                        CustomAccessibilityAction(context.getString(R.string.feed_move_up)) {
                                            move(keys.indexOf(name), keys.indexOf(name) - 1)
                                            true
                                        },
                                        CustomAccessibilityAction(context.getString(R.string.feed_move_down)) {
                                            move(keys.indexOf(name), keys.indexOf(name) + 1)
                                            true
                                        },
                                    )
                            }.pointerInput(name) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        dragging = name
                                        dragOffset = 0f
                                    },
                                    onDragEnd = {
                                        dragging = null
                                        dragOffset = 0f
                                    },
                                    onDragCancel = {
                                        dragging = null
                                        dragOffset = 0f
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount.y
                                        val current = keys.indexOf(name)
                                        val half = rowHeight / 2f
                                        if (rowHeight > 0 && dragOffset > half && current < keys.lastIndex) {
                                            move(current, current + 1)
                                            dragOffset -= rowHeight
                                        } else if (rowHeight > 0 && dragOffset < -half && current > 0) {
                                            move(current, current - 1)
                                            dragOffset += rowHeight
                                        }
                                    },
                                )
                            }.padding(horizontal = 4.dp),
                ) {
                    // Settings: handle first and a switch at the end; lists: a checkbox first and the handle at the end
                    if (switches) {
                        Icon(
                            Icons.Filled.DragHandle,
                            contentDescription = stringResource(R.string.reorder),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    } else {
                        Checkbox(checked = on, enabled = canToggle, onCheckedChange = toggle)
                    }
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                    ) {
                        Text(
                            if (numbered) "${index + 1}. ${label(name)}" else label(name),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        summary(name)?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (switches) {
                        Switch(checked = on, enabled = canToggle, onCheckedChange = toggle, modifier = Modifier.padding(end = 12.dp))
                    } else {
                        Icon(
                            Icons.Filled.DragHandle,
                            contentDescription = stringResource(R.string.reorder),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }
    }
}
// 8SIX <--
