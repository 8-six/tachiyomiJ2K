package eu.kanade.tachiyomi.core.data

/** Library works tracked by one tracker and the mean of their scores, in the tracker's own scale. */
data class TrackerStatistics(
    val syncId: Int,
    val works: Long,
    val meanScore: Double?,
)
