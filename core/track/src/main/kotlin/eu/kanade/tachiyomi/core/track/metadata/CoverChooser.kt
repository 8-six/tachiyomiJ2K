package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.CoverCandidate

/**
 * Picks the cover to use of those the trackers of a series offer: the newest of the sharpest [CoverQuality] there is.
 * A cover with a volume or season number is newer than one without, which is mostly the cover of the first volume.
 */
object CoverChooser {
    /**
     * @param candidates in the order of the trackers, which decides between covers that are just as good.
     * @param measure the size of an image, asked for those that were offered without one. Null if it can't be told.
     *   [ImageDimensions.measure] reads it from the start of the image.
     */
    suspend fun choose(
        candidates: List<CoverCandidate>,
        measure: suspend (url: String) -> Pair<Int, Int>?,
    ): CoverCandidate? {
        // A cover that has nothing to be compared with isn't looked at.
        if (candidates.size <= 1) return candidates.firstOrNull()

        val measured =
            candidates.map { candidate ->
                if (candidate.width != null && candidate.height != null) {
                    candidate
                } else {
                    measure(candidate.url)?.let { (width, height) -> candidate.copy(width = width, height = height) }
                        ?: candidate
                }
            }

        val best =
            measured.withIndex().maxWithOrNull(
                compareBy<IndexedValue<CoverCandidate>>(
                    { it.value.quality },
                    { it.value.number ?: Double.NEGATIVE_INFINITY },
                    { it.value.pixels },
                    { -it.index },
                ),
            )

        return best?.value
    }
}
