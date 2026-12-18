package eu.kanade.tachiyomi.feature.more.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.stats.StatsSort
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import java.time.LocalDate

/** J2K's detailed statistics: the library grouped by one stat, or the reading of one week for the read duration. */
@Immutable
data class StatsDetailsUiState(
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
    val stat: StatsStat = StatsStat.SERIES_TYPE,
    val sort: StatsSort = StatsSort.COUNT_DESC,
    val filters: List<StatsFilterGroup> = emptyList(),
    val rows: List<StatsDetailsRow> = emptyList(),
    val period: StatsPeriod? = null,
    val selectedDay: LocalDate? = null,
) {
    /** The read duration lists titles of a week, so it neither sorts nor filters. */
    val isSortable: Boolean
        get() = stat.isSortable

    val isEmpty: Boolean
        get() = !isLoading && !isLoadFailed && rows.isEmpty()
}
