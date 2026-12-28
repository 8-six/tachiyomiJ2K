package eu.kanade.tachiyomi.feature.more.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsEvent
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsUiState
import eu.kanade.tachiyomi.feature.more.state.StatsFilterGroup
import eu.kanade.tachiyomi.feature.more.state.StatsFilterKind
import eu.kanade.tachiyomi.core.ui.R as UiR

/** J2K's chip row above the chart: the stat shown and the filters of the other stats. */
@Composable
internal fun StatsDetailsChips(
    state: StatsDetailsUiState,
    onEvent: (StatsDetailsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .horizontalScroll(state = rememberScrollState())
                .padding(horizontal = scaled(16.dp), vertical = scaled(4.dp)),
        horizontalArrangement = Arrangement.spacedBy(scaled(8.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.filters.any { group -> group.isActive }) {
            TachiTextButton(onClick = { onEvent(StatsDetailsEvent.FiltersCleared) }) {
                Text(text = stringResource(R.string.stats_filters_clear_all))
            }
        }

        StatsMenuChip(
            label = stringResource(statName(state.stat)),
            isSelected = false,
            iconRes = R.drawable.ic_more_query_stats_24dp,
        ) { close ->
            StatsStat.entries.forEach { stat ->
                ChoiceItem(text = stringResource(statName(stat)), isChosen = stat == state.stat) {
                    close()
                    onEvent(StatsDetailsEvent.StatSelected(stat))
                }
            }
        }

        state.filters.forEach { group -> FilterChip(group = group, onEvent = onEvent) }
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
        iconRes = if (group.isActive) null else filterIcon(group.kind),
        onClear =
            if (group.isActive) {
                { onEvent(StatsDetailsEvent.FilterCleared(group.kind)) }
            } else {
                null
            },
    ) { close ->
        group.choices.forEach { choice ->
            // The menu stays open, so several values can be picked in a row.
            TachiMenuItem(
                text = { Text(text = choice.label.text()) },
                onClick = { onEvent(StatsDetailsEvent.FilterToggled(choice.key)) },
                leadingIcon = { TachiCheckbox(checked = choice.isSelected) },
            )
        }

        if (group.isActive) {
            TachiDivider()
            TachiMenuItem(
                text = { Text(text = stringResource(UiR.string.ui_clear)) },
                onClick = {
                    close()
                    onEvent(StatsDetailsEvent.FilterCleared(group.kind))
                },
            )
        }
    }
}

@DrawableRes
private fun filterIcon(kind: StatsFilterKind): Int? =
    when (kind) {
        StatsFilterKind.SERIES_TYPE -> R.drawable.ic_stats_style_24dp
        StatsFilterKind.STATUS -> R.drawable.ic_stats_clock_24dp
        StatsFilterKind.LANGUAGE -> R.drawable.ic_more_translate_24dp
        StatsFilterKind.CATEGORY -> R.drawable.ic_more_label_outline_24dp
        StatsFilterKind.SOURCE -> null
    }

@Composable
private fun ChoiceItem(
    text: String,
    isChosen: Boolean,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(text = text) },
        onClick = onClick,
        modifier = Modifier.semantics { selected = isChosen },
        leadingIcon = {
            if (isChosen) Icon(imageVector = Icons.Filled.Check, contentDescription = null)
        },
    )
}
