package eu.kanade.tachiyomi.domain.track

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * The library update's tracker steps. A failing tracker is skipped; neither call throws for a tracker's failure, so a
 * work's update never fails because of its trackers.
 */
interface LibraryTrackSync {
    /**
     * J2K's tracking update: reads every linked, logged-in tracker of [key] again, then syncs read chapters both ways
     * with enhanced trackers, and with every tracker when `pref_auto_sync_progress_from_trackers_key` is on.
     */
    suspend fun refresh(key: WorkKey)

    /** For a work that just got new chapters: the same two-way sync, with only the trackers that sync it. */
    suspend fun syncProgress(key: WorkKey)
}
