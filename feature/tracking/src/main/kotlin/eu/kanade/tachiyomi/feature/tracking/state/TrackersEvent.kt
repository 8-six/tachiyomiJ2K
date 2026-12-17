package eu.kanade.tachiyomi.feature.tracking.state

sealed interface TrackersEvent {
    /** The screen came back, maybe from the browser: the logged-in states are read again. */
    data object Resumed : TrackersEvent

    data class UpdateAfterReadingToggled(
        val isEnabled: Boolean,
    ) : TrackersEvent

    data class UpdateWhenMarkedReadToggled(
        val isEnabled: Boolean,
    ) : TrackersEvent

    data class AutoSyncToggled(
        val isEnabled: Boolean,
    ) : TrackersEvent

    /** A logged-out tracker's row: the browser login or J2K's login dialog. */
    data class LoginClicked(
        val syncId: Int,
    ) : TrackersEvent

    data class CredentialsSubmitted(
        val username: String,
        val password: String,
    ) : TrackersEvent

    /** A logged-in tracker's row, which asks before logging out as J2K does. */
    data class LogoutClicked(
        val syncId: Int,
    ) : TrackersEvent

    data object LogoutConfirmed : TrackersEvent

    /** J2K's enhanced rows turn the tracker on and off with a tap. */
    data class EnhancedToggled(
        val syncId: Int,
    ) : TrackersEvent

    data object ScoringUpdateClicked : TrackersEvent

    data object AuthUrlOpened : TrackersEvent

    data object DialogDismissed : TrackersEvent

    data object MessageShown : TrackersEvent
}
