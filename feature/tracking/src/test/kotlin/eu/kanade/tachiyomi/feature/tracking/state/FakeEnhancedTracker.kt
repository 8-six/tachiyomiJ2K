package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.EnhancedTrackService
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackStore

/** An enhanced tracker for the source class [SOURCE_CLASS], which matches works by their address. */
internal class FakeEnhancedTracker(
    id: Int,
    store: TrackStore,
) : FakeTracker(id = id, store = store, name = "Server $id"),
    EnhancedTrackService {
    var match: TrackSearch? = null

    override val acceptedSources: List<String> = listOf(SOURCE_CLASS)

    override fun loginNoop() {
        logIn()
    }

    override suspend fun match(workUrl: String): TrackSearch? = match

    companion object {
        const val SOURCE_CLASS = "test.ServerSource"
    }
}
