package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.data.stats.StatsKey
import eu.kanade.tachiyomi.core.data.stats.StatsSort
import eu.kanade.tachiyomi.core.data.stats.StatsStat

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

    data object Retry : StatsDetailsEvent
}
