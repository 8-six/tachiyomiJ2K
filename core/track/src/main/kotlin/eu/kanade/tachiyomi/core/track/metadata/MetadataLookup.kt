package eu.kanade.tachiyomi.core.track.metadata

/** The answer of [TrackMetadataSync.lookup]: [names] are the trackers' names by the id in [covers]' source. */
data class MetadataLookup(
    val metadata: TrackWorkMetadata?,
    val covers: List<TrackWorkMetadata.CoverCandidate> = emptyList(),
    val names: Map<Int, String> = emptyMap(),
    val failures: List<String> = emptyList(),
)
