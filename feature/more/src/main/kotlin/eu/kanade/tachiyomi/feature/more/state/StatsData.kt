package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.data.LibraryOverview
import eu.kanade.tachiyomi.core.data.ReadingDay
import eu.kanade.tachiyomi.core.data.StatisticsCount
import eu.kanade.tachiyomi.core.data.TrackerStatistics
import eu.kanade.tachiyomi.core.domain.MediaKind

/** Raw repository results for one load, before names and empty days are filled in. */
data class StatsData(
    val overview: LibraryOverview,
    val statuses: List<StatisticsCount<Int>>,
    val kinds: List<StatisticsCount<MediaKind>>,
    val sources: List<StatisticsCount<Long>>,
    val trackers: List<TrackerStatistics>,
    val days: List<ReadingDay>,
    val downloadedChapters: Long = 0L,
)
