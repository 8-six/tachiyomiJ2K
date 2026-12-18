package eu.kanade.tachiyomi.core.data.stats

import java.time.ZoneId

/** What only the app knows about a work's source and tracker. */
interface StatsLookup {
    /** The source's name, used to tell manhwa and webtoons apart as the library does; null when not installed. */
    fun sourceName(sourceId: Long): String?

    /** The source's language tag, null when unknown. */
    fun sourceLanguage(sourceId: Long): String? = null

    /** [score] on 10 points, as the tracker converts it; null when the tracker is unknown. */
    fun tenPointScore(
        syncId: Int,
        score: Double,
    ): Double? = score

    /** The time zone the start year is counted in. */
    fun zone(): ZoneId
}
