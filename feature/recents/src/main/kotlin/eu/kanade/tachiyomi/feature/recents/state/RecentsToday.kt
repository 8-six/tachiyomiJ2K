package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.feature.recents.RecentsClock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The day it is where the user is. */
internal data class RecentsToday(
    val date: LocalDate,
    val zone: ZoneId,
)

internal fun RecentsClock.today(): RecentsToday {
    val zone = zone()

    return RecentsToday(date = Instant.ofEpochMilli(now()).atZone(zone).toLocalDate(), zone = zone)
}
