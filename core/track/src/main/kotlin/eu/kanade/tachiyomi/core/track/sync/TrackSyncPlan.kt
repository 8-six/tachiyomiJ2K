package eu.kanade.tachiyomi.core.track.sync

/**
 * How a work's chapters and one tracker's progress meet, as J2K's `computeTrackSync` works it out.
 *
 * [chaptersToMarkRead] are the unread chapters the tracker counts as read. [localLastRead] is the last chapter of the
 * unbroken run of read chapters from the first one, 0 when the first one is unread.
 */
data class TrackSyncPlan(
    val chaptersToMarkRead: List<String>,
    val localLastRead: Float,
)
