package eu.kanade.tachiyomi.feature.more.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.components.MoreTopBar
import eu.kanade.tachiyomi.feature.more.components.StatsDetailsChips
import eu.kanade.tachiyomi.feature.more.components.StatsDetailsRowItem
import eu.kanade.tachiyomi.feature.more.components.StatsPeriodRow
import eu.kanade.tachiyomi.feature.more.components.statsPalette
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsEvent
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsRow
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsUiState
import eu.kanade.tachiyomi.feature.more.state.StatsLabel

/** J2K's detailed statistics: chips to pick the stat, its sort and filters, then one row per group. */
@Composable
fun StatsDetailsContent(
    state: StatsDetailsUiState,
    onEvent: (StatsDetailsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { MoreTopBar(title = stringResource(R.string.stats_details), onBack = onBack) },
    ) { padding ->
        val bodyModifier = Modifier.fillMaxSize().padding(padding)

        when {
            state.isLoadFailed -> {
                ErrorState(
                    title = stringResource(R.string.stats_load_failed),
                    retryLabel = stringResource(R.string.stats_retry),
                    onRetry = { onEvent(StatsDetailsEvent.Retry) },
                    modifier = bodyModifier,
                )
            }

            // The first load has nothing to show yet; a week loading keeps the chips and the week in view.
            state.isLoading && state.period == null -> {
                LoadingState(modifier = bodyModifier, label = stringResource(R.string.stats_loading))
            }

            else -> {
                val palette = statsPalette()

                LazyColumn(modifier = bodyModifier) {
                    detailsItems(state = state, palette = palette, onEvent = onEvent)
                }
            }
        }
    }
}

private fun LazyListScope.detailsItems(
    state: StatsDetailsUiState,
    palette: List<Color>,
    onEvent: (StatsDetailsEvent) -> Unit,
) {
    val isByDuration = state.stat == StatsStat.READ_DURATION
    val largest = state.rows.maxOfOrNull { row -> if (isByDuration) row.readDuration else row.count.toLong() } ?: 1L

    item(key = "chips") { StatsDetailsChips(state = state, onEvent = onEvent) }

    state.period?.let { period ->
        item(key = "period") {
            StatsPeriodRow(period = period, onMove = { weeks -> onEvent(StatsDetailsEvent.PeriodMoved(weeks)) })
        }
    }

    when {
        state.isLoading -> {
            item(key = "loading") {
                LoadingState(modifier = Modifier.fillMaxWidth().padding(24.dp))
            }
        }

        state.rows.isEmpty() -> {
            item(key = "empty") {
                val empty = if (isByDuration) R.string.stats_period_empty else R.string.stats_details_empty

                Text(
                    text = stringResource(empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                )
            }
        }

        else -> {
            itemsIndexed(state.rows, key = { index, row -> "$index:${row.label}" }) { index, row ->
                StatsDetailsRowItem(
                    row = row,
                    largest = largest,
                    color = palette[index % palette.size],
                    isByDuration = isByDuration,
                )
            }
        }
    }
}

@Preview
@Composable
private fun StatsDetailsContentPreview() {
    TachiTheme(dynamicColor = false) {
        StatsDetailsContent(
            state =
                StatsDetailsUiState(
                    isLoading = false,
                    rows =
                        listOf(
                            StatsDetailsRow(
                                label = StatsLabel.Series(SeriesType.MANGA),
                                count = 24,
                                meanScore = 7.8,
                                chaptersRead = 812,
                                totalChapters = 1430,
                                readDuration = 86_400_000L,
                            ),
                            StatsDetailsRow(
                                label = StatsLabel.Series(SeriesType.WEBTOON),
                                count = 9,
                                chaptersRead = 240,
                                totalChapters = 600,
                            ),
                        ),
                ),
            onEvent = {},
            onBack = {},
        )
    }
}
