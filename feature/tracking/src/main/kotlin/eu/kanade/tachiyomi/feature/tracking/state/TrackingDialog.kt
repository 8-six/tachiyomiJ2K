package eu.kanade.tachiyomi.feature.tracking.state

/** The dialog the tracking sheet shows over itself, for the tracker [syncId]. */
sealed interface TrackingDialog {
    val syncId: Int

    /** The user name and password of a tracker that has no browser login. */
    data class Login(
        override val syncId: Int,
    ) : TrackingDialog

    data class Status(
        override val syncId: Int,
    ) : TrackingDialog

    data class Score(
        override val syncId: Int,
    ) : TrackingDialog

    data class Chapters(
        override val syncId: Int,
    ) : TrackingDialog

    data class ReadingDate(
        override val syncId: Int,
        val date: TrackDate,
    ) : TrackingDialog

    data class Remove(
        override val syncId: Int,
    ) : TrackingDialog

    /** J2K asks whether to remove the old entry from the tracker before linking another one. */
    data class Replace(
        override val syncId: Int,
        val resultIndex: Int,
        val isPrivate: Boolean,
    ) : TrackingDialog
}
