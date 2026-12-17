package eu.kanade.tachiyomi.feature.tracking.state

/** The dialog that the tracking settings show for the tracker [syncId]. */
sealed interface TrackersDialog {
    val syncId: Int

    /** J2K's login dialog of the trackers that log in with a user name and password. */
    data class Credentials(
        override val syncId: Int,
    ) : TrackersDialog

    /** J2K's "Log out from %1$s?". */
    data class Logout(
        override val syncId: Int,
    ) : TrackersDialog
}
