package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.Field

/** How a sync of a work's details from its trackers ended. */
sealed interface MetadataSyncResult {
    /** No tracker that is turned on can provide details for the work. */
    data object NoSources : MetadataSyncResult

    /** Every tracker asked failed, with what each said, as `name: message`. */
    data class Failed(
        val reasons: List<String>,
    ) : MetadataSyncResult

    /**
     * The details that changed, and what went wrong without stopping the sync, like a cover that didn't load.
     * [isCoverMissed] when a cover was wanted and none of those offered could be had.
     */
    data class Synced(
        val changed: Set<Field>,
        val warnings: List<String> = emptyList(),
        val isCoverMissed: Boolean = false,
    ) : MetadataSyncResult
}
