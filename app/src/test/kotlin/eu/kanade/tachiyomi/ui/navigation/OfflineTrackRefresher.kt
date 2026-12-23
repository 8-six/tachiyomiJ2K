package eu.kanade.tachiyomi.ui.navigation

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.tracking.state.TrackRefresher

/** The tracking sheet without a network, so navigation tests never call a tracker. */
internal object OfflineTrackRefresher : TrackRefresher {
    override val isOnline: Boolean = false

    override suspend fun refresh(
        key: WorkKey,
        syncId: Int,
    ) = Unit

    override suspend fun syncDetails(key: WorkKey) = Unit
}
