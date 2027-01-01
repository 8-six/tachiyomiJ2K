package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.CoverCandidate

/**
 * Orders the covers the trackers of a series offer, the one to use first: the newest of the sharpest [CoverQuality]
 * there is. A cover with a volume or season number is newer than one without, which is mostly the cover of the first
 * volume.
 */
object CoverChooser {
    /**
     * The [candidates], best first. Those that don't show the front are left out unless there is nothing else.
     *
     * @param candidates in the order of the trackers, which decides between covers that are just as good.
     * @param measure the size of an image, asked for those that were offered without one. Null if it can't be told.
     *   [ImageDimensions.measure] reads it from the start of the image.
     */
    suspend fun rank(
        candidates: List<CoverCandidate>,
        measure: suspend (url: String) -> Pair<Int, Int>?,
    ): List<CoverCandidate> {
        val fronts = candidates.filter { it.isFront }.ifEmpty { candidates }

        // A cover that has nothing to be compared with isn't looked at.
        if (fronts.size <= 1) return fronts

        val measured =
            fronts.map { candidate ->
                if (candidate.width != null && candidate.height != null) {
                    candidate
                } else {
                    measure(candidate.url)?.let { (width, height) -> candidate.copy(width = width, height = height) }
                        ?: candidate
                }
            }

        // The sort is stable, so the trackers' order is left to decide.
        return measured.sortedWith(
            compareByDescending<CoverCandidate> { it.quality }
                .thenByDescending { it.number ?: Double.NEGATIVE_INFINITY }
                .thenByDescending { it.pixels },
        )
    }
}
