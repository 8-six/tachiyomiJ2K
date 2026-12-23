package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CompletableDeferred

/** Records what the sheet refreshes and does [onRefresh] for it. A set [gate] holds every refresh until it opens. */
internal class FakeTrackRefresher : TrackRefresher {
    val refreshed = mutableListOf<Int>()
    var detailSyncs = 0
    var gate: CompletableDeferred<Unit>? = null
    var onRefresh: suspend (Int) -> Unit = {}

    override var isOnline: Boolean = true

    override suspend fun refresh(
        key: WorkKey,
        syncId: Int,
    ) {
        refreshed += syncId
        gate?.await()
        onRefresh(syncId)
    }

    override suspend fun syncDetails(key: WorkKey) {
        detailSyncs++
    }
}
