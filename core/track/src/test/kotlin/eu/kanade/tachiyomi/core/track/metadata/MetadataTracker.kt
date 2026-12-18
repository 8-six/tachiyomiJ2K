package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackStore
import eu.kanade.tachiyomi.core.track.sync.SyncTracker

/** A tracker that gives [details] for any entry, and [searchResults] when searched; [failure] makes both fail. */
internal class MetadataTracker(
    id: Int,
    store: TrackStore,
    var details: TrackWorkMetadata = TrackWorkMetadata(),
    override val supportsAnonymousMetadata: Boolean = false,
) : SyncTracker(id, store) {
    var searchResults: List<TrackSearch> = emptyList()
    val asked = mutableListOf<Track>()
    val searches = mutableListOf<String>()

    override val supportsMetadata: Boolean = true

    override suspend fun metadata(track: Track): TrackWorkMetadata {
        failure?.let { throw it }
        asked += track

        return details
    }

    override suspend fun search(query: String): List<TrackSearch> {
        failure?.let { throw it }
        searches += query

        return searchResults
    }
}
