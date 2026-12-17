package eu.kanade.tachiyomi.core.track.sync

/** What the app's settings and the device say about syncing trackers now. Read on every call, never cached. */
interface TrackSyncConditions {
    /** J2K's `pref_auto_update_manga_sync_key`. */
    val isUpdatedAfterReading: Boolean

    /** J2K's `track_marked_as_read`. */
    val isUpdatedWhenMarkedRead: Boolean

    /** J2K's `pref_auto_sync_progress_from_trackers_key`. */
    val isProgressSyncedFromTrackers: Boolean

    val isOnline: Boolean

    /** Whether incognito mode covers the source, globally or through its extension. */
    fun isIncognito(sourceId: Long): Boolean
}
