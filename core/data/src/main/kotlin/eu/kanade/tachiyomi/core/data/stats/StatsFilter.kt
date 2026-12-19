package eu.kanade.tachiyomi.core.data.stats

import eu.kanade.tachiyomi.domain.library.SeriesType

/** J2K's filter chips; an empty set doesn't filter. Categories hold [StatsCategory.DEFAULT_ID] for no category. */
data class StatsFilter(
    val seriesTypes: Set<SeriesType> = emptySet(),
    val sources: Set<Long> = emptySet(),
    val statuses: Set<Int> = emptySet(),
    val languages: Set<String> = emptySet(),
    val categories: Set<Long> = emptySet(),
)
