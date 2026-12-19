package eu.kanade.tachiyomi.data.shortcut

/**
 * The square of a cover that a shortcut icon shows, as J2K's `toSquare`: centred across, and a quarter of the way
 * down the spare height, because the subject of a cover usually sits a little under its top.
 */
data class CoverCrop(
    val x: Int,
    val y: Int,
    val side: Int,
) {
    companion object {
        private const val TOP_BIAS = 0.25

        fun square(
            width: Int,
            height: Int,
        ): CoverCrop {
            val side = width.coerceAtMost(height)

            return CoverCrop(x = (width - side) / 2, y = ((height - side) / 2 * TOP_BIAS).toInt(), side = side)
        }
    }
}
