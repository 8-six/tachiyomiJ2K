package eu.kanade.tachiyomi.feature.tracking.state

/** Where a browser login of one tracker stands. */
sealed interface TrackerLoginStatus {
    /** The authorization page is open; the redirect has not come back yet. */
    data object Waiting : TrackerLoginStatus

    /** The redirect came back and the token is being fetched. */
    data object Finishing : TrackerLoginStatus

    data object Done : TrackerLoginStatus

    data class Failed(
        val error: TrackingError,
    ) : TrackerLoginStatus
}
