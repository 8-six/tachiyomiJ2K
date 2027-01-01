package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CompletableDeferred

class FakeEntryMetadata : EntryMetadata {
    var found = EntryLookup()
    var coverBytes: ByteArray? = null
    var services = emptyList<EntryDetailsService>()
    var isRefreshing = true
    val refreshed = mutableListOf<WorkKey>()
    var isFollowed = false
    var follows = 0
    var lookups = 0
    var coversAnswered = 0

    /** While set, the call waits for it, as a slow service does. */
    var lookupGate: CompletableDeferred<Unit>? = null
    var coverGate: CompletableDeferred<Unit>? = null

    /** Covers by address that answer on their own time, instead of [coverBytes]. */
    val slowCovers = mutableMapOf<String, CompletableDeferred<CoverChange>>()

    override suspend fun lookup(key: WorkKey): EntryLookup {
        lookups++
        lookupGate?.await()

        return found
    }

    override suspend fun cover(url: String): CoverChange {
        slowCovers[url]?.let { slow -> return slow.await() }

        coverGate?.await()
        coversAnswered++

        return coverBytes?.let(CoverChange::Replace) ?: CoverChange.Keep
    }

    override suspend fun services(key: WorkKey): List<EntryDetailsService> = services

    override suspend fun sync(key: WorkKey): EntrySyncResult = EntrySyncResult.SYNCED

    override suspend fun follow(
        key: WorkKey,
        onAsked: () -> Unit,
    ): Boolean {
        follows++

        if (isFollowed) onAsked()

        return isFollowed
    }

    override suspend fun refreshTracking(key: WorkKey): Boolean {
        refreshed += key

        return isRefreshing
    }
}
