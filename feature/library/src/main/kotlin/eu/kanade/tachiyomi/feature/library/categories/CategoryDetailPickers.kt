package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.CategoryDetails
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.feature.library.R

// J2K's smart category statuses, by their stored `tracker_status` value.
private val TrackerStatuses =
    listOf(
        0 to R.string.library_category_status_none,
        1 to R.string.library_category_status_reading,
        2 to R.string.library_category_status_completed,
        3 to R.string.library_category_status_planning,
        4 to R.string.library_category_status_on_hold,
        5 to R.string.library_category_status_dropped,
    )

// J2K's category update schedules in hours; 0 follows the global one.
private val UpdateIntervals =
    listOf(
        0 to R.string.library_category_interval_global,
        6 to R.string.library_category_interval_6h,
        12 to R.string.library_category_interval_12h,
        24 to R.string.library_category_interval_daily,
        48 to R.string.library_category_interval_2d,
        72 to R.string.library_category_interval_3d,
        168 to R.string.library_category_interval_weekly,
    )

private val RowMinHeight = 48.dp

/** The categories that can hold [editing]: neither itself nor one of its descendants, so no cycle forms. */
internal fun CategoryRows.parentOptions(editing: CategoryRow?): List<String> {
    if (editing == null) return items.map { row -> row.name }

    val blocked = mutableSetOf(editing.name)
    var frontier = setOf(editing.name)

    while (frontier.isNotEmpty()) {
        frontier = items.filter { row -> row.details.parentName in frontier }.map { row -> row.name }.toSet() - blocked
        blocked += frontier
    }

    return items.map { row -> row.name }.filterNot { name -> name in blocked }
}

/** J2K's parent, tracker status and update schedule buttons of Manage category, each opening a single choice. */
@Suppress("UnstableCollections") // Built for each dialog recomposition from the rows.
@Composable
internal fun CategoryDetailPickers(
    details: CategoryDetails,
    parents: List<String>,
    onChange: (CategoryDetails) -> Unit,
    modifier: Modifier = Modifier,
) {
    val none = stringResource(R.string.library_category_parent_none)

    Column(modifier = modifier) {
        if (parents.isNotEmpty() || details.parentName != null) {
            ChoiceRow(
                label = stringResource(R.string.library_category_parent),
                options = listOf(none) + parents,
                selected = details.parentName?.let { name -> parents.indexOf(name) + 1 } ?: 0,
                onSelect = { index -> onChange(details.copy(parentName = parents.getOrNull(index - 1))) },
            )
        }

        ChoiceRow(
            label = stringResource(R.string.library_category_status),
            options = TrackerStatuses.map { (_, label) -> stringResource(label) },
            selected = TrackerStatuses.indexOfFirst { (value, _) -> value == details.trackerStatus }.coerceAtLeast(0),
            onSelect = { index -> onChange(details.copy(trackerStatus = TrackerStatuses[index].first)) },
        )

        ChoiceRow(
            label = stringResource(R.string.library_category_interval),
            options = UpdateIntervals.map { (_, label) -> stringResource(label) },
            selected = UpdateIntervals.indexOfFirst { (value, _) -> value == details.updateInterval }.coerceAtLeast(0),
            onSelect = { index -> onChange(details.copy(updateInterval = UpdateIntervals[index].first)) },
        )
    }
}

@Suppress("UnstableCollections") // Built for each dialog recomposition.
@Composable
private fun ChoiceRow(
    label: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = RowMinHeight)
                .clickable(role = Role.Button) { isOpen = true }
                .padding(vertical = 8.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = options.getOrElse(selected) { options.first() },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (isOpen) {
            TachiAlertDialog(
                onDismissRequest = { isOpen = false },
                title = { Text(text = label) },
                text = {
                    Column(modifier = Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                        options.forEachIndexed { index, option ->
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = RowMinHeight)
                                        .selectable(selected = index == selected, role = Role.RadioButton) {
                                            onSelect(index)
                                            isOpen = false
                                        },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = index == selected, onClick = null)
                                Text(text = option, modifier = Modifier.padding(start = 16.dp))
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { isOpen = false }) { Text(text = stringResource(android.R.string.cancel)) }
                },
            )
        }
    }
}
