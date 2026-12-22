package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.domain.WorkKey

/** What the trackers and public catalogs (MangaBaka among them) offer the details screen. The app implements it. */
interface EntryMetadata {
    /** What they say of the work and every cover they have, without saving anything. */
    suspend fun lookup(key: WorkKey): EntryLookup

    /** The cover at [url] as a custom cover, or [CoverChange.Keep] when it can't be loaded. */
    suspend fun cover(url: String): CoverChange

    /** The trackers details can be taken from, first the preferred one. */
    suspend fun services(key: WorkKey): List<EntryDetailsService>

    /** J2K's "Sync details from trackers": saves what they say as the user's edits. */
    suspend fun sync(key: WorkKey): EntrySyncResult

    /** J2K's "Refresh tracking". */
    suspend fun refreshTracking(key: WorkKey)
}
