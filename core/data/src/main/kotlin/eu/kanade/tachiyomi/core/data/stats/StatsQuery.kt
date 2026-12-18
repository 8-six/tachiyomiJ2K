package eu.kanade.tachiyomi.core.data.stats

/** What the detailed statistics show: one stat, sorted and filtered. */
data class StatsQuery(
    val stat: StatsStat = StatsStat.SERIES_TYPE,
    val sort: StatsSort = StatsSort.COUNT_DESC,
    val filter: StatsFilter = StatsFilter(),
)
