package eu.kanade.tachiyomi.feature.more.state

import java.time.LocalDate

/** One bar of the last week chart: chapters last read that day. */
data class StatsDay(
    val day: LocalDate,
    val chapters: Int,
    val readDuration: Long,
)
