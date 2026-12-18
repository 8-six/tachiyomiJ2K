package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.stats.StatsSort
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsEvent
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsUiState
import eu.kanade.tachiyomi.feature.more.state.StatsFilterGroup

/** J2K's chips over the chart: the stat shown, its sort and the filters of the other stats. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StatsDetailsChips(
    state: StatsDetailsUiState,
    onEvent: (StatsDetailsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatsMenuChip(label = stringResource(statName(state.stat)), isSelected = true) { close ->
            StatsStat.entries.forEach { stat ->
                ChoiceItem(text = stringResource(statName(stat)), isChosen = stat == state.stat) {
                    close()
                    onEvent(StatsDetailsEvent.StatSelected(stat))
                }
            }
        }

        if (state.isSortable) {
            StatsMenuChip(label = stringResource(sortName(state.sort)), isSelected = false) { close ->
                StatsSort.entries.forEach { sort ->
                    ChoiceItem(text = stringResource(sortName(sort)), isChosen = sort == state.sort) {
                        close()
                        onEvent(StatsDetailsEvent.SortSelected(sort))
                    }
                }
            }
        }

        state.filters.forEach { group -> FilterChip(group = group, onEvent = onEvent) }

        if (state.filters.any { group -> group.isActive }) {
            TextButton(onClick = { onEvent(StatsDetailsEvent.FiltersCleared) }) {
                Text(text = stringResource(R.string.stats_filters_clear_all))
            }
        }
    }
}

@Composable
private fun FilterChip(
    group: StatsFilterGroup,
    onEvent: (StatsDetailsEvent) -> Unit,
) {
    val selectedChoices = group.choices.filter { choice -> choice.isSelected }
    val label =
        when {
            selectedChoices.isEmpty() -> {
                stringResource(filterName(group.kind))
            }

            selectedChoices.size == 1 -> {
                selectedChoices.single().label.text()
            }

            else -> {
                pluralStringResource(
                    id = R.plurals.stats_filter_selected,
                    count = selectedChoices.size,
                    selectedChoices.size,
                )
            }
        }

    StatsMenuChip(
        label = label,
        isSelected = group.isActive,
        onClear =
            if (group.isActive) {
                { onEvent(StatsDetailsEvent.FilterCleared(group.kind)) }
            } else {
                null
            },
    ) { close ->
        group.choices.forEach { choice ->
            // The menu stays open, so several values can be picked in a row.
            DropdownMenuItem(
                text = { Text(text = choice.label.text()) },
                onClick = { onEvent(StatsDetailsEvent.FilterToggled(choice.key)) },
                leadingIcon = { Checkbox(checked = choice.isSelected, onCheckedChange = null) },
            )
        }

        if (group.isActive) {
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.stats_filter_clear)) },
                onClick = {
                    close()
                    onEvent(StatsDetailsEvent.FilterCleared(group.kind))
                },
            )
        }
    }
}

@Composable
private fun ChoiceItem(
    text: String,
    isChosen: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(text = text) },
        onClick = onClick,
        modifier = Modifier.semantics { selected = isChosen },
        leadingIcon = {
            if (isChosen) Icon(imageVector = Icons.Filled.Check, contentDescription = null)
        },
    )
}
