package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.data.stats.StatsLookup

/**
 * What only the app knows: source and tracker names (null falls back to the id), source languages, tracker scores on
 * 10 points, the downloaded chapters, the clock and the time zone.
 */
interface StatsEnvironment : StatsLookup {
    fun trackerName(syncId: Int): String?

    fun nowMillis(): Long

    /** The chapters in the download folders, temporary ones left out. */
    suspend fun downloadedChapters(): Long = 0L
}
