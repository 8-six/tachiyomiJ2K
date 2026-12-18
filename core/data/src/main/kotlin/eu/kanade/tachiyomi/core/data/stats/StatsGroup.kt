package eu.kanade.tachiyomi.core.data.stats

/** One row of J2K's detailed statistics: the works in a group, their mean 10 point score, chapters and time read. */
data class StatsGroup(
    val key: StatsKey,
    val count: Int,
    val meanScore: Double? = null,
    val chaptersRead: Int = 0,
    val totalChapters: Int = 0,
    val readDuration: Long = 0L,
)
