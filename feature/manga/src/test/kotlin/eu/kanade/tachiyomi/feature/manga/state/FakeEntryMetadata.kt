package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.domain.WorkKey

class FakeEntryMetadata : EntryMetadata {
    var found = EntryLookup()
    var coverBytes: ByteArray? = null
    var services = emptyList<EntryDetailsService>()
    val refreshed = mutableListOf<WorkKey>()

    override suspend fun lookup(key: WorkKey): EntryLookup = found

    override suspend fun cover(url: String): CoverChange = coverBytes?.let(CoverChange::Replace) ?: CoverChange.Keep

    override suspend fun services(key: WorkKey): List<EntryDetailsService> = services

    override suspend fun sync(key: WorkKey): EntrySyncResult = EntrySyncResult.SYNCED

    override suspend fun refreshTracking(key: WorkKey) {
        refreshed += key
    }
}
