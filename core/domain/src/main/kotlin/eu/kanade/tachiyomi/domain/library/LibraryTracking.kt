package eu.kanade.tachiyomi.domain.library

data class LibraryTracking(
    val trackedBy: Set<Long> = emptySet(),
    val status: TrackingStatus? = null,
    val score: Float = 0f,
)
