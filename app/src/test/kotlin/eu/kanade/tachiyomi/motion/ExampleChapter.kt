package eu.kanade.tachiyomi.motion

import java.time.LocalDate
import java.time.ZoneId

internal data class ExampleChapter(
    val number: Int,
    val title: String,
    val releasedAt: Long,
) {
    val path: String = "/$number"
}

internal fun momentOf(
    daysAgo: Long,
    hour: Int,
    minute: Int = 0,
): Long =
    LocalDate
        .now()
        .minusDays(daysAgo)
        .atTime(hour, minute)
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
