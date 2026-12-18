package eu.kanade.tachiyomi.core.data

import java.time.LocalDate

/** Reading on one day, from the history: chapters last read that day and their read time in milliseconds. */
data class ReadingDay(
    val day: LocalDate,
    val chapters: Int,
    val readDuration: Long,
)
