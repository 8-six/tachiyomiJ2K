package eu.kanade.tachiyomi.feature.more.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.components.MoreRow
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
private val TileGap = 8.dp
private val DetailsTop = 12.dp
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
        TachiCardGroups(modifier = Modifier.padding(top = scaled(DetailsTop))) {
            MoreRow(
                icon = R.drawable.ic_more_query_stats_24dp,
                title = stringResource(R.string.stats_details),
                onClick = onOpenDetails,
            )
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

@Composable
private fun Totals(state: StatsUiState) {
    val overview = state.overview

    TotalsGrid {
        StatsTile(value = overview.works.toString(), label = stringResource(R.string.stats_works))
        StatsTile(value = overview.chapters.toString(), label = stringResource(R.string.stats_chapters))
        StatsTile(value = overview.readChapters.toString(), label = stringResource(R.string.stats_read))
        StatsTile(value = overview.trackedWorks.toString(), label = stringResource(R.string.stats_tracked))
        StatsTile(value = overview.localWorks.toString(), label = stringResource(R.string.stats_local))
        StatsTile(value = state.downloadedChapters.toString(), label = stringResource(R.string.stats_downloaded))
        StatsTile(value = overview.sources.toString(), label = stringResource(R.string.stats_sources))
        StatsTile(
            value = durationText(overview.readDuration),
            label = stringResource(R.string.stats_read_duration),
        )
    }
}

// Every tile has the height of the tallest one. The tiles of a last row that is not full share its width.
@Composable
private fun TotalsGrid(tiles: @Composable () -> Unit) {
    val gap = scaled(TileGap)

    Layout(content = tiles, modifier = Modifier.padding(horizontal = TachiTokens.CardMargin, vertical = scaled(4.dp))) {
        found,
        constraints,
        ->
        val gapPx = gap.roundToPx()
        val rows = found.chunked(TILES_IN_ROW)
        val widths = rows.map { row -> (constraints.maxWidth - gapPx * (row.size - 1)) / row.size }
        val height = found.maxOf { tile -> tile.maxIntrinsicHeight(widths.first()) }
        val placed =
            rows.zip(widths) { row, width ->
                row.map { tile -> tile.measure(Constraints.fixed(width = width, height = height)) }
            }

        layout(width = constraints.maxWidth, height = rows.size * (height + gapPx) - gapPx) {
            placed.forEachIndexed { index, row ->
                row.forEachIndexed { place, tile ->
                    tile.placeRelative(x = place * (tile.width + gapPx), y = index * (height + gapPx))
                }
            }
        }
    }
}
