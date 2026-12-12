package eu.kanade.tachiyomi.ui.manga.chapter

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.android.material.bottomsheet.BottomSheetBehavior
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.util.chapter.ScanlatorStats
import eu.kanade.tachiyomi.widget.ComposeBottomSheetDialog
import eu.kanade.tachiyomi.widget.ReorderableToggleList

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

@Composable
private fun ReorderableGroups(
    groups: MutableList<String>,
    stats: Map<String, ScanlatorStats>,
    hidden: MutableList<String>,
    onMoved: () -> Unit,
) {
    // Keep at least one group shown, a series with every group hidden would show no chapters
    ReorderableToggleList(
        keys = groups,
        off = hidden,
        label = { it },
        summary = { name ->
            stats[name]?.let { stat -> pluralStringResource(R.plurals.scanlator_coverage, stat.count, stat.count, stat.ranges) }
        },
        onMoved = onMoved,
    )
}
// 8SIX <--
