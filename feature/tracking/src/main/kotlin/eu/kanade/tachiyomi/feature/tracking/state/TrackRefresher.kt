package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** Reads a work's trackers again for the tracking sheet, as J2K's `refreshTracking`. The app implements it. */
interface TrackRefresher {
    val isOnline: Boolean

    /**
     * Reads the entry of [key] on the tracker [syncId] and saves it, syncing read chapters both ways where the
     * settings ask for it. Throws an `IOException` when the tracker fails.
     */
    suspend fun refresh(
        key: WorkKey,
        syncId: Int,
    )

    /**
     * J2K's "Keep details in sync", after the trackers were read. Does nothing unless the user turned it on, and a
     * failure never reaches the caller.
     */
    suspend fun syncDetails(key: WorkKey)
}
