package eu.kanade.tachiyomi.feature.more.state

import java.time.LocalDate

/** The week the read duration covers, both days included, and the time read in it. */
data class StatsPeriod(
    val start: LocalDate,
    val end: LocalDate,
    val readDuration: Long = 0L,
    val isLatest: Boolean = true,
)
