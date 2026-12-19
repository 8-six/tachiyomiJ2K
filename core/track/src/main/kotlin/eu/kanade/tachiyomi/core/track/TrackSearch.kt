package eu.kanade.tachiyomi.core.track

/** A search result of a tracker: the [track] to bind, with what the result list shows about the series. */
data class TrackSearch(
    val track: Track,
    val coverUrl: String = "",
    val summary: String = "",
    val publishingStatus: String = "",
    val publishingType: String = "",
    val startDate: String = "",
)
