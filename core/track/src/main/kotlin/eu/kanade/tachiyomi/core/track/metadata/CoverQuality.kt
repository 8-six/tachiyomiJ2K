package eu.kanade.tachiyomi.core.track.metadata

/**
 * How well an image serves as a cover, from its size alone and worst first. Covers of the same quality are told apart
 * by what they show: above [GOOD] more pixels are not seen on a phone, but an old cover is.
 */
internal enum class CoverQuality {
    /** Wider than tall: a banner. */
    BANNER,

    /** Nobody said how big it is. */
    UNKNOWN,

    /** A thumbnail, blurred wherever it is shown. */
    TINY,

    /** Fine in a list and soft on the work's page, or not shaped like a cover. */
    LOW,

    /** Sharp on the work's page. */
    GOOD,
    ;

    companion object {
        // A cover this much wider than tall is a banner.
        private const val BANNER_RATIO = 1.1

        // Printed volumes and the covers of webtoon sites, width over height. Outside it are strips and square icons.
        private const val MIN_COVER_RATIO = 0.55
        private const val MAX_COVER_RATIO = 0.85

        private const val LOW_WIDTH = 350
        private const val GOOD_WIDTH = 600

        fun ofSize(
            width: Int?,
            height: Int?,
        ): CoverQuality {
            if (width == null || height == null || minOf(a = width, b = height) <= 0) return UNKNOWN

            val ratio = width.toDouble() / height

            return when {
                ratio > BANNER_RATIO -> BANNER
                width < LOW_WIDTH -> TINY
                width < GOOD_WIDTH || ratio !in MIN_COVER_RATIO..MAX_COVER_RATIO -> LOW
                else -> GOOD
            }
        }
    }
}
