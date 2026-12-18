package eu.kanade.tachiyomi.feature.reader.shared.lut

/**
 * A 3D colour lookup table from an Adobe or Resolve `.cube` file: [size]³ RGB entries in file order, red changing
 * fastest, then green, then blue, each scaled to 0..1 by the file's domain.
 */
class CubeLut internal constructor(
    val size: Int,
    private val values: FloatArray,
) {
    init {
        require(size in MIN_SIZE..MAX_SIZE) { "LUT size $size is outside $MIN_SIZE..$MAX_SIZE" }
        require(values.size == size * size * size * CHANNELS) { "Wrong number of LUT values" }
    }

    /**
     * The table as an image strip [size]² wide and [size] tall, one opaque ARGB pixel per entry: blue picks the
     * square, red the column inside it and green the row, which the page shader samples with linear filtering.
     */
    fun toStripPixels(): IntArray {
        val width = size * size
        val pixels = IntArray(width * size)

        for (blue in 0 until size) {
            for (green in 0 until size) {
                for (red in 0 until size) {
                    val entry = ((blue * size + green) * size + red) * CHANNELS

                    pixels[green * width + blue * size + red] =
                        OPAQUE or
                        (channel(values[entry]) shl RED_SHIFT) or
                        (channel(values[entry + 1]) shl GREEN_SHIFT) or
                        channel(values[entry + 2])
                }
            }
        }

        return pixels
    }

    /** The table's output for an input colour on one of its grid points, each channel an index in 0 until [size]. */
    fun entry(
        red: Int,
        green: Int,
        blue: Int,
    ): FloatArray {
        val index = ((blue * size + green) * size + red) * CHANNELS

        return values.copyOfRange(fromIndex = index, toIndex = index + CHANNELS)
    }

    private fun channel(value: Float): Int =
        (value.coerceIn(minimumValue = 0f, maximumValue = 1f) * CHANNEL_MAX + ROUNDING).toInt()

    companion object {
        const val MIN_SIZE = 2

        /** Larger tables only cost memory and parse time: 64 steps are already finer than 8-bit pages need. */
        const val MAX_SIZE = 64

        internal const val CHANNELS = 3

        private const val OPAQUE = 0xFF shl 24
        private const val RED_SHIFT = 16
        private const val GREEN_SHIFT = 8
        private const val CHANNEL_MAX = 255f
        private const val ROUNDING = 0.5f
    }
}
