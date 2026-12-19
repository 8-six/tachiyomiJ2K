package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.CoverCandidate

/** Picks the best cover of those the trackers of a series offer: the one with the most pixels. */
object CoverChooser {
    // A cover this much wider than tall is a banner.
    private const val LANDSCAPE_RATIO = 1.1

    /**
     * @param candidates in the order of the trackers, which decides between covers of the same size.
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

        // Covers are portrait. A wide image is a banner, it is only used when there is nothing else.
        val best =
            measured.withIndex().maxWithOrNull(
                compareBy<IndexedValue<CoverCandidate>>(
                    { !it.value.isLandscape() },
                    { it.value.pixels },
                    { -it.index },
                ),
            )

        return best?.value
    }

    private fun CoverCandidate.isLandscape(): Boolean =
        width != null && height != null && width > height * LANDSCAPE_RATIO
}
