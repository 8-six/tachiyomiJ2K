package eu.kanade.tachiyomi.feature.recents

import java.time.ZoneId

/** The time the Recents screens group by; tests pin it so a day or week boundary is fixed. */
interface RecentsClock {
    fun now(): Long

    fun zone(): ZoneId
}
