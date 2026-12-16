package eu.kanade.tachiyomi.core.download

object TallImageSplitPolicy {
    private const val SPLIT_MARKER = "__"
    private const val TALL_RATIO = 3

    // Matches J2K's integer ratio so boundary images split exactly as they do there.
    fun shouldSplit(
        enabled: Boolean,
        fileName: String,
        isAnimated: Boolean,
        width: Int,
        height: Int,
    ): Boolean {
        require(width > 0) { "width must be > 0, was $width" }
        require(height > 0) { "height must be > 0, was $height" }

        if (!enabled || isAnimated || SPLIT_MARKER in fileName) return false

        return height / width > TALL_RATIO
    }
}
