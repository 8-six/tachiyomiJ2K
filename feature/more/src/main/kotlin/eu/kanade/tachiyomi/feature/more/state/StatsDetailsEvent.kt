package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.data.stats.StatsKey
import eu.kanade.tachiyomi.core.data.stats.StatsSort
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import java.time.LocalDate

sealed interface StatsDetailsEvent {
    data class StatSelected(
        val stat: StatsStat,
    ) : StatsDetailsEvent

    data class SortSelected(
        val sort: StatsSort,
    ) : StatsDetailsEvent

    /** Adds the value of [key] to its filter, or takes it out. */
    data class FilterToggled(
        val key: StatsKey,
    ) : StatsDetailsEvent

    data class FilterCleared(
        val kind: StatsFilterKind,
    ) : StatsDetailsEvent

    /** Moves the read duration's week by [weeks], back when negative. */
    data class PeriodMoved(
        val weeks: Int,
    ) : StatsDetailsEvent

    /** Moves the read duration's period by [days], back when negative. */
    data class PeriodShifted(
        val days: Int,
    ) : StatsDetailsEvent

    /** Shows the read duration between [start] and [end], both days included. */
    data class RangeSelected(
        val start: LocalDate,
        val end: LocalDate,
    ) : StatsDetailsEvent

    /** Highlights [day] in the period, or clears the highlight when null or already picked. */
    data class DaySelected(
        val day: LocalDate,
    ) : StatsDetailsEvent

    data object FiltersCleared : StatsDetailsEvent

    /** Back on the page: the filtered library may have changed the works, as J2K's `updateStatsPage` handles. */
    data object Resumed : StatsDetailsEvent

    data object Retry : StatsDetailsEvent
}
