package eu.kanade.tachiyomi.core.data.stats

import eu.kanade.tachiyomi.domain.library.SeriesType

/** The values the filter chips offer: those the library has. */
data class StatsOptions(
    val seriesTypes: List<SeriesType> = emptyList(),
    val sources: List<Long> = emptyList(),
    val statuses: List<Int> = emptyList(),
    val languages: List<String> = emptyList(),
    val categories: List<StatsCategory> = emptyList(),
)
