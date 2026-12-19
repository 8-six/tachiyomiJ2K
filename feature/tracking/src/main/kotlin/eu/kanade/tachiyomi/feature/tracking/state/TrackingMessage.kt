package eu.kanade.tachiyomi.feature.tracking.state

/** A one-time message of the tracking sheet, as J2K's toasts. */
sealed interface TrackingMessage {
    data class Failed(
        val serviceName: String,
        val error: TrackingError,
    ) : TrackingMessage

    data object NoMatch : TrackingMessage
}
