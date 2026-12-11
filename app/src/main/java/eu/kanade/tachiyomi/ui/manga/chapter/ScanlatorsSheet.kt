package eu.kanade.tachiyomi.ui.manga.chapter

import androidx.activity.ComponentActivity
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.google.android.material.bottomsheet.BottomSheetBehavior
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.util.chapter.ScanlatorStats
import eu.kanade.tachiyomi.widget.ComposeBottomSheetDialog

// 8SIX -->

/** What the scanlator sheet saves: [priority] is null when the order wasn't touched. */
class ScanlatorSettings(
    val mergeMode: Int,
    val priority: List<String>?,
    val hidden: Set<String>,
)

/**
 * One place for a series' scanlator groups: smart merge mode, which group wins when several have
 * the same chapter (drag to reorder), which groups are shown, and how much each one covers.
 */
object ScanlatorsSheet {
    fun show(
        activity: ComponentActivity,
        accent: Int?,
        mergeMode: Int,
        order: List<String>,
        stats: Map<String, ScanlatorStats>,
        hidden: Set<String>,
        onSave: (ScanlatorSettings) -> Unit,
    ) {
        val dialog = ComposeBottomSheetDialog(activity, accent)
        dialog.setContent {
            ScanlatorsContent(
                mergeMode = mergeMode,
                order = order,
                stats = stats,
                hidden = hidden,
                onSave = {
                    onSave(it)
                    dialog.dismiss()
                },
                onCancel = { dialog.dismiss() },
            )
        }
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
        dialog.show()
    }
}

@Composable
private fun ScanlatorsContent(
    mergeMode: Int,
    order: List<String>,
    stats: Map<String, ScanlatorStats>,
    hidden: Set<String>,
    onSave: (ScanlatorSettings) -> Unit,
    onCancel: () -> Unit,
) {
    var mode by remember { mutableIntStateOf(mergeMode) }
    val groups = remember { mutableStateListOf(*order.toTypedArray()) }
    val hiddenGroups = remember { mutableStateListOf(*hidden.filter { it in order }.toTypedArray()) }
    // null: order untouched, false: reset to the coverage order, true: dragged
    var priorityChanged by remember { mutableStateOf<Boolean?>(null) }

    Column(
        modifier =
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
    ) {
        Text(
            stringResource(R.string.scanlators),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Text(
            stringResource(R.string.smart_scanlator_merge),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        )
        listOf(R.string.smart_merge_follow_global, R.string.smart_merge_always, R.string.smart_merge_never)
            .forEachIndexed { index, label ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = mode == index, onClick = { mode = index })
                            .padding(horizontal = 4.dp),
                ) {
                    RadioButton(selected = mode == index, onClick = null, modifier = Modifier.padding(12.dp))
                    Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
                }
            }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        Text(
            stringResource(R.string.scanlator_priority),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Text(
            stringResource(R.string.scanlator_sheet_info),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        ReorderableGroups(
            groups = groups,
            stats = stats,
            hidden = hiddenGroups,
            onMoved = { priorityChanged = true },
        )
        Row(
            horizontalArrangement = Arrangement.End,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            TextButton(onClick = {
                groups.sortWith(compareByDescending<String> { stats[it]?.count ?: 0 }.thenBy { it.lowercase() })
                hiddenGroups.clear()
                priorityChanged = false
            }) { Text(stringResource(R.string.reset)) }
            TextButton(onClick = onCancel) { Text(stringResource(android.R.string.cancel)) }
            TextButton(onClick = {
                onSave(
                    ScanlatorSettings(
                        mergeMode = mode,
                        priority =
                            when (priorityChanged) {
                                null -> null
                                false -> emptyList()
                                true -> groups.toList()
                            },
                        hidden = hiddenGroups.toSet(),
                    ),
                )
            }) { Text(stringResource(R.string.save)) }
        }
    }
}

/**
 * Rows that move by long-pressing and dragging. The list is short (the groups of one series), so a
 * plain column is used and a row swaps with its neighbour once dragged past half of its height.
 */
@Composable
private fun ReorderableGroups(
    groups: MutableList<String>,
    stats: Map<String, ScanlatorStats>,
    hidden: MutableList<String>,
    onMoved: () -> Unit,
) {
    var dragging by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var rowHeight by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    fun move(
        from: Int,
        to: Int,
    ) {
        if (from == to || to !in groups.indices) return
        groups.add(to, groups.removeAt(from))
        onMoved()
    }

    Column {
        groups.forEachIndexed { index, name ->
            // Keyed by name so a row keeps its drag gesture while it moves through the list
            key(name) {
                val isDragging = dragging == name
                val shown = name !in hidden
                // Keep at least one group shown, a series with every group hidden would show no chapters
                val canHide = !shown || groups.count { it !in hidden } > 1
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
                                            move(groups.indexOf(name), groups.indexOf(name) - 1)
                                            true
                                        },
                                        CustomAccessibilityAction(context.getString(R.string.feed_move_down)) {
                                            move(groups.indexOf(name), groups.indexOf(name) + 1)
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
                                        val current = groups.indexOf(name)
                                        val half = rowHeight / 2f
                                        if (rowHeight > 0 && dragOffset > half && current < groups.lastIndex) {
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
                    Checkbox(
                        checked = shown,
                        enabled = canHide,
                        onCheckedChange = { checked -> if (checked) hidden.remove(name) else hidden.add(name) },
                    )
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(vertical = 8.dp),
                    ) {
                        Text(
                            "${index + 1}. $name",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (shown) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        stats[name]?.let { stat ->
                            Text(
                                pluralStringResource(R.plurals.scanlator_coverage, stat.count, stat.count, stat.ranges),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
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
// 8SIX <--
