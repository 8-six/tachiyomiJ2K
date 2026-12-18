package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * Told when the sheet links a work to a tracker, for J2K's "Sync details when adding a tracker". It runs after the link
 * is saved and must not throw, since the link already succeeded; the app syncs the details in its own scope.
 */
fun interface TrackLinkListener {
    fun onLinked(
        key: WorkKey,
        syncId: Int,
    )
}
