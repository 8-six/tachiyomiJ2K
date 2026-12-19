package eu.kanade.tachiyomi.feature.tracking.state

/** A one-time message of the tracking settings, as J2K's toasts. */
sealed interface TrackersMessage {
    data class LoggedIn(
        val serviceName: String,
    ) : TrackersMessage

    data class Failed(
        val serviceName: String,
        val error: TrackingError,
    ) : TrackersMessage

    data object ScoringUpdated : TrackersMessage

    data object ScoringFailed : TrackersMessage
}
