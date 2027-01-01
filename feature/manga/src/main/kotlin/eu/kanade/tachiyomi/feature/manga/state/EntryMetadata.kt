package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * What the trackers and public catalogs (MangaBaka among them) offer the details screen. The app implements it. No call
 * throws for a service's failure: it is in the answer.
 */
interface EntryMetadata {
    /** What they say of the work and every cover they have, without saving anything. */
    suspend fun lookup(key: WorkKey): EntryLookup

    /** The cover at [url] as a custom cover, or [CoverChange.Keep] when it can't be loaded. */
    suspend fun cover(url: String): CoverChange

    /** The pixel size of the picture at [url], for a service that doesn't say; null when it can't be read. */
    suspend fun coverSize(url: String): Pair<Int, Int>? = null

    /** The trackers details can be taken from, first the preferred one. */
    suspend fun services(key: WorkKey): List<EntryDetailsService>

    /** J2K's "Sync details from trackers": saves what they say as the user's edits. */
    suspend fun sync(key: WorkKey): EntrySyncResult

    /**
     * The sync that goes with the user's refresh of the work: what an earlier sync wrote, its cover too, follows the
     * tracker it came from. [onAsked] runs once there is something to ask. True when a detail changed.
     */
    suspend fun follow(
        key: WorkKey,
        onAsked: () -> Unit,
    ): Boolean

    /** J2K's "Refresh tracking"; false when it could not run. */
    suspend fun refreshTracking(key: WorkKey): Boolean
}
