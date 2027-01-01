package eu.kanade.tachiyomi.core.track.metadata

/**
 * The answer of [TrackMetadataSync.lookup]. [metadata] is what the trackers say together, [offers] what each says by
 * its id, and [bestCoverUrl] is the one of [covers] a sync would take. [names] are the trackers' names by id, and
 * [failures] the names of those that could not be asked.
 */
data class MetadataLookup(
    val metadata: TrackWorkMetadata?,
    val covers: List<TrackWorkMetadata.CoverCandidate> = emptyList(),
    val bestCoverUrl: String? = null,
    val names: Map<Int, String> = emptyMap(),
    val offers: List<Pair<Int, TrackWorkMetadata>> = emptyList(),
    val failures: List<String> = emptyList(),
)
