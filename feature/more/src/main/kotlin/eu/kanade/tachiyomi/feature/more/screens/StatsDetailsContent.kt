package eu.kanade.tachiyomi.feature.more.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.domain.library.LibraryScope
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.components.StatsDetailsChart
import eu.kanade.tachiyomi.feature.more.components.StatsDetailsChips
import eu.kanade.tachiyomi.feature.more.components.StatsDetailsRowItem
import eu.kanade.tachiyomi.feature.more.components.StatsDetailsTopBar
import eu.kanade.tachiyomi.feature.more.components.StatsPeriodActions
import eu.kanade.tachiyomi.feature.more.components.StatsPeriodRow
import eu.kanade.tachiyomi.feature.more.components.StatsRowStyle
import eu.kanade.tachiyomi.feature.more.components.StatsSortRow
import eu.kanade.tachiyomi.feature.more.components.statsPalette
import eu.kanade.tachiyomi.feature.more.components.text
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsEvent
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsRow
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsUiState
import eu.kanade.tachiyomi.feature.more.state.StatsLabel
import eu.kanade.tachiyomi.feature.more.state.chartValues

/** J2K's detailed statistics: chips to pick the stat, its sort and filters, the chart and one row per group. */
@Suppress("LongParameterList") // The state, its events and the pages it opens.
@Composable
fun StatsDetailsContent(
    state: StatsDetailsUiState,
    onEvent: (StatsDetailsEvent) -> Unit,
    onBack: () -> Unit,
    onOpenWork: (WorkKey) -> Unit,
    onOpenLibrary: (title: String, scope: LibraryScope) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var isSearching by rememberSaveable { mutableStateOf(false) }

    TachiScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            StatsDetailsTopBar(
                title = stringResource(R.string.stats_details),
                isSearching = isSearching,
                query = query,
                onQueryChange = { value -> query = value },
                onSearchOpen = { isSearching = true },
                onSearchClose = {
                    isSearching = false
                    query = ""
                },
                onBack = onBack,
            )
        },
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
                val trimmed = query.trim()
                val visibleRows = mutableListOf<StatsDetailsRow>()

                for (row in state.rows) {
                    if (trimmed.isEmpty() || row.label.text().contains(trimmed, ignoreCase = true)) {
                        visibleRows += row
                    }
                }

                LazyColumn(modifier = bodyModifier) {
                    detailsItems(
                        state = state,
                        rows = visibleRows,
                        palette = palette,
                        onEvent = onEvent,
                        onOpenWork = onOpenWork,
                        onOpenLibrary = onOpenLibrary,
                    )
                }
            }
        }
    }
}

@Suppress("LongParameterList") // The list needs the state, its rows and the same callbacks as the page.
private fun LazyListScope.detailsItems(
    state: StatsDetailsUiState,
    rows: List<StatsDetailsRow>,
    palette: List<Color>,
    onEvent: (StatsDetailsEvent) -> Unit,
    onOpenWork: (WorkKey) -> Unit,
    onOpenLibrary: (title: String, scope: LibraryScope) -> Unit,
) {
    item(key = "chips") { StatsDetailsChips(state = state, onEvent = onEvent) }

    // The read duration lists one work per row for a week: it has no sort to pick, as in J2K.
    if (state.stat != StatsStat.READ_DURATION) {
        item(key = "sort") {
            StatsSortRow(sort = state.sort, onSortSelect = { sort -> onEvent(StatsDetailsEvent.SortSelected(sort)) })
        }
    }

    state.period?.let { period ->
        item(key = "period") {
            StatsPeriodRow(
                period = period,
                selectedDay = state.selectedDay,
                actions =
                    StatsPeriodActions(
                        onMove = { weeks -> onEvent(StatsDetailsEvent.PeriodMoved(weeks)) },
                        onShift = { days -> onEvent(StatsDetailsEvent.PeriodShifted(days)) },
                        onSelectRange = { start, end -> onEvent(StatsDetailsEvent.RangeSelected(start, end)) },
                        onSelectDay = { day -> onEvent(StatsDetailsEvent.DaySelected(day)) },
                    ),
            )
        }
    }

    chartItem(state = state, rows = rows)

    when {
        state.isLoading -> {
            loadingItem()
        }

        rows.isEmpty() -> {
            emptyItem(state = state, hasQuery = state.rows.isNotEmpty())
        }

        else -> {
            rowItems(
                state = state,
                rows = rows,
                palette = palette,
                onOpenWork = onOpenWork,
                onOpenLibrary = onOpenLibrary,
            )
        }
    }
}

private fun LazyListScope.chartItem(
    state: StatsDetailsUiState,
    rows: List<StatsDetailsRow>,
) {
    if (rows.isEmpty() || state.isLoading) return

    item(key = "chart") {
        StatsDetailsChart(
            stat = state.stat,
            values = rows.chartValues(state.stat),
            modifier = Modifier.padding(horizontal = scaled(16.dp), vertical = scaled(8.dp)),
        )
    }
}

private fun LazyListScope.loadingItem() {
    item(key = "loading") {
        LoadingState(modifier = Modifier.fillMaxWidth().padding(scaled(24.dp)))
    }
}

private fun LazyListScope.emptyItem(
    state: StatsDetailsUiState,
    hasQuery: Boolean,
) {
    item(key = "empty") {
        val empty =
            when {
                hasQuery -> R.string.stats_search_empty
                state.stat == StatsStat.READ_DURATION -> R.string.stats_period_empty
                else -> R.string.stats_details_empty
            }

        EmptyState(
            title = stringResource(empty),
            icon = if (hasQuery) Icons.Default.Search else Icons.Outlined.Info,
        )
    }
}

private fun LazyListScope.rowItems(
    state: StatsDetailsUiState,
    rows: List<StatsDetailsRow>,
    palette: List<Color>,
    onOpenWork: (WorkKey) -> Unit,
    onOpenLibrary: (title: String, scope: LibraryScope) -> Unit,
) {
    val isByDuration = state.stat == StatsStat.READ_DURATION
    val largest = rows.maxOfOrNull { row -> if (isByDuration) row.readDuration else row.count.toLong() } ?: 1L
    val total = rows.sumOf { row -> row.count }
    val totalRead = rows.sumOf { row -> row.chaptersRead }

    itemsIndexed(rows, key = { index, row -> "$index:${row.label}" }) { index, row ->
        val title = groupTitle(stat = state.stat, row = row)
        val open = row.scope?.let { scope -> { onOpenLibrary(title, scope) } }

        StatsDetailsRowItem(
            row = row,
            stat = state.stat,
            style =
                StatsRowStyle(
                    index = index,
                    totalCount = total,
                    totalChaptersRead = totalRead,
                    largest = largest,
                    color = palette[index % palette.size],
                    isByDuration = isByDuration,
                ),
            onClick = row.workKey?.let { key -> { onOpenWork(key) } } ?: open,
            modifier = Modifier.tachiCardRow(isFirst = index == 0, isLast = index == rows.lastIndex),
        )
    }
}

// J2K's title for the group's works: a score with its star, a length in chapters, or the group's own name.
@Composable
@ReadOnlyComposable
private fun groupTitle(
    stat: StatsStat,
    row: StatsDetailsRow,
): String {
    val label = row.label.text()

    return when {
        stat == StatsStat.LENGTH -> {
            val last = row.scope?.run { chapters?.last } ?: 0

            pluralStringResource(id = R.plurals.stats_length_title, count = last, label)
        }

        stat == StatsStat.SCORE && row.label is StatsLabel.Named -> {
            "$label★"
        }

        else -> {
            label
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
            onOpenWork = {},
            onOpenLibrary = { _, _ -> },
        )
    }
}
