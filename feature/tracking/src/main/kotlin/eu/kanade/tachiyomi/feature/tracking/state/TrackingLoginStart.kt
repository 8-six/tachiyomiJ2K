package eu.kanade.tachiyomi.feature.tracking.state

/** What tapping log in asks of the sheet. */
sealed interface TrackingLoginStart {
    data class Browser(
        val url: String,
    ) : TrackingLoginStart

    data class Failed(
        val message: TrackingMessage,
    ) : TrackingLoginStart

    data object Credentials : TrackingLoginStart

    /** An enhanced tracker has no account: it is on. */
    data object Done : TrackingLoginStart
}
