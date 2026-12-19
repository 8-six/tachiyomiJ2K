package eu.kanade.tachiyomi.core.track.metadata

/** The publishing status of a work, with the values of J2K's `SManga` status constants, which the app stores. */
object WorkPublishingStatus {
    const val UNKNOWN = 0
    const val ONGOING = 1
    const val COMPLETED = 2
    const val LICENSED = 3
    const val PUBLISHING_FINISHED = 4
    const val CANCELLED = 5
    const val ON_HIATUS = 6
}
