package eu.kanade.tachiyomi.feature.more.state

import java.time.ZoneId

/** What only the app knows: source and tracker names (null falls back to the id), the clock and the time zone. */
interface StatsEnvironment {
    fun sourceName(sourceId: Long): String?

    fun trackerName(syncId: Int): String?

    fun nowMillis(): Long

    fun zone(): ZoneId
}
