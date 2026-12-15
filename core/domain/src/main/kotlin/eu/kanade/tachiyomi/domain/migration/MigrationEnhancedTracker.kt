package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * Mirrors J2K's EnhancedTrackService acceptance check. A migration rewrites the tracking URL to the
 * destination path only when one service accepts both source and destination; otherwise the source
 * track is dropped, because an enhanced track bound to the old source no longer applies.
 */
fun interface MigrationEnhancedTracker {
    fun accepts(key: WorkKey): Boolean
}
