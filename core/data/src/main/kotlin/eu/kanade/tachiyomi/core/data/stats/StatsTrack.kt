package eu.kanade.tachiyomi.core.data.stats

/** A tracker entry's score as the tracker stores it; 0 is not scored. */
data class StatsTrack(
    val syncId: Int,
    val score: Double,
)
