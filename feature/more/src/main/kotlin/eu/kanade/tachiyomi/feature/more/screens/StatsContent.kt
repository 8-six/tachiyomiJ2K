package eu.kanade.tachiyomi.feature.more.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiTonalButton
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.components.MoreTopBar
import eu.kanade.tachiyomi.feature.more.components.StatsBars
import eu.kanade.tachiyomi.feature.more.components.StatsDays
import eu.kanade.tachiyomi.feature.more.components.StatsDonut
import eu.kanade.tachiyomi.feature.more.components.StatsSection
import eu.kanade.tachiyomi.feature.more.components.StatsSlices
import eu.kanade.tachiyomi.feature.more.components.StatsTile
import eu.kanade.tachiyomi.feature.more.components.StatsWeek
import eu.kanade.tachiyomi.feature.more.components.durationText
import eu.kanade.tachiyomi.feature.more.state.StatsUiState

private const val TILES_IN_ROW = 3
private const val MAX_SOURCES_IN_CHART = 10

/**
 * J2K's statistics: totals and the way to the detailed ones, then works by status, type, source and tracker, and the
 * last week of reading.
 */
@Composable
fun StatsContent(
    state: StatsUiState,
    onRetry: () -> Unit,
    onOpenDetails: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { MoreTopBar(title = stringResource(R.string.more_statistics), onBack = onBack) },
    ) { padding ->
        val bodyModifier = Modifier.fillMaxSize().padding(padding)

        when {
            state.isLoading -> {
                LoadingState(modifier = bodyModifier, label = stringResource(R.string.stats_loading))
            }

            state.isLoadFailed -> {
                ErrorState(
                    title = stringResource(R.string.stats_load_failed),
                    retryLabel = stringResource(R.string.stats_retry),
                    onRetry = onRetry,
                    modifier = bodyModifier,
                )
            }

            state.isEmpty -> {
                EmptyState(title = stringResource(R.string.stats_empty), modifier = bodyModifier)
            }

            else -> {
                LazyColumn(modifier = bodyModifier) {
                    statsItems(state = state, onOpenDetails = onOpenDetails)
                }
            }
        }
    }
}

private fun LazyListScope.statsItems(
    state: StatsUiState,
    onOpenDetails: () -> Unit,
) {
    item(key = "totals") { Totals(state) }
    item(key = "details") {
        TachiTonalButton(onClick = onOpenDetails, modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(text = stringResource(R.string.stats_details))
        }
    }

    item(key = "week") {
        StatsSection(title = stringResource(R.string.stats_read_last_week)) { StatsWeek(days = StatsDays(state.days)) }
    }

    if (state.statuses.isNotEmpty()) {
        item(key = "status") {
            StatsSection(title = stringResource(R.string.stats_by_status)) {
                StatsDonut(slices = StatsSlices(state.statuses))
            }
        }
    }

    if (state.kinds.size > 1) {
        item(key = "kind") {
            StatsSection(title = stringResource(R.string.stats_by_type)) {
                StatsBars(slices = StatsSlices(state.kinds))
            }
        }
    }

    if (state.sources.isNotEmpty()) {
        item(key = "source") {
            StatsSection(title = stringResource(R.string.stats_by_source)) {
                StatsBars(slices = StatsSlices(state.sources.take(MAX_SOURCES_IN_CHART)))
            }
        }
    }

    if (state.trackers.isNotEmpty()) {
        item(key = "tracker") {
            StatsSection(title = stringResource(R.string.stats_by_tracker)) {
                StatsBars(slices = StatsSlices(state.trackers))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Totals(state: StatsUiState) {
    val overview = state.overview

    FlowRow(
        modifier = Modifier.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = TILES_IN_ROW,
    ) {
        val tile = Modifier.weight(1f).fillMaxRowHeight()

        StatsTile(value = overview.works.toString(), label = stringResource(R.string.stats_works), modifier = tile)
        StatsTile(
            value = overview.chapters.toString(),
            label = stringResource(R.string.stats_chapters),
            modifier = tile,
        )
        StatsTile(
            value = overview.readChapters.toString(),
            label = stringResource(R.string.stats_read),
            modifier = tile,
        )
        StatsTile(
            value = overview.trackedWorks.toString(),
            label = stringResource(R.string.stats_tracked),
            modifier = tile,
        )
        StatsTile(value = overview.localWorks.toString(), label = stringResource(R.string.stats_local), modifier = tile)
        StatsTile(
            value = state.downloadedChapters.toString(),
            label = stringResource(R.string.stats_downloaded),
            modifier = tile,
        )
        StatsTile(value = overview.sources.toString(), label = stringResource(R.string.stats_sources), modifier = tile)
        StatsTile(
            value = durationText(overview.readDuration),
            label = stringResource(R.string.stats_read_duration),
            modifier = tile,
        )
    }
}
