package eu.kanade.tachiyomi.ui.reader.gpu

// 8SIX -->

/**
 * A 3D color lookup table read from an Adobe/Resolve `.cube` file: [size]³ RGB entries, red changing fastest, then
 * green, then blue, each in 0..1 after the file's domain is applied.
 */
class CubeLut(
    val size: Int,
    /** r, g, b of every entry in file order. */
    val values: FloatArray,
) {
    init {
        require(values.size == size * size * size * 3) { "Wrong number of LUT entries" }
    }

    /**
     * The table as an image strip [size]² wide and [size] tall, one ARGB pixel per entry: blue picks the square,
     * red the column inside it and green the row, which the page shader samples with filtering.
     */
    fun toStripPixels(): IntArray {
        val width = size * size
        val pixels = IntArray(width * size)
        for (b in 0 until size) {
            for (g in 0 until size) {
                for (r in 0 until size) {
                    val i = ((b * size + g) * size + r) * 3
                    pixels[g * width + b * size + r] =
                        (0xFF shl 24) or (channel(values[i]) shl 16) or (channel(values[i + 1]) shl 8) or channel(values[i + 2])
                }
            }
        }
        return pixels
    }

    private fun channel(value: Float) = (value.coerceIn(0f, 1f) * 255f + 0.5f).toInt()

    companion object {
        /** Larger tables only cost memory: 64 is already finer than the 8-bit pages. */
        const val MAX_SIZE = 64

        /**
         * Reads a `.cube` file's text. Only 3D tables are supported.
         *
         * @throws IllegalArgumentException when it isn't a 3D table this can use.
         */
        fun parse(text: String): CubeLut {
            var size = 0
            var min = floatArrayOf(0f, 0f, 0f)
            var max = floatArrayOf(1f, 1f, 1f)
            var values: FloatArray? = null
            var count = 0
            text.lineSequence().forEach { raw ->
                val line = raw.substringBefore('#').trim()
                if (line.isEmpty()) return@forEach
                val parts = line.split(Regex("\\s+"))
                when (parts[0].uppercase()) {
                    "TITLE" -> Unit
                    "LUT_1D_SIZE" -> throw IllegalArgumentException("1D LUTs are not supported")
                    "LUT_3D_SIZE" -> {
                        size = parts.getOrNull(1)?.toIntOrNull() ?: throw IllegalArgumentException("Bad LUT_3D_SIZE")
                        require(size in 2..MAX_SIZE) { "LUT size must be between 2 and $MAX_SIZE" }
                        values = FloatArray(size * size * size * 3)
                    }
                    "DOMAIN_MIN" -> min = floats(parts)
                    "DOMAIN_MAX" -> max = floats(parts)
                    else -> {
                        val table = values ?: return@forEach // other keywords before the size
                        val rgb = parts.take(3).map { it.toFloatOrNull() }
                        if (parts.size < 3 || rgb.any { it == null }) return@forEach
                        require(count < size * size * size) { "Too many LUT entries" }
                        for (c in 0..2) {
                            val range = (max[c] - min[c]).takeIf { it != 0f } ?: 1f
                            table[count * 3 + c] = (rgb[c]!! - min[c]) / range
                        }
                        count++
                    }
                }
            }
            val table = values ?: throw IllegalArgumentException("Not a 3D .cube LUT")
            require(count == size * size * size) { "LUT has $count of ${size * size * size} entries" }
            return CubeLut(size, table)
        }

        private fun floats(parts: List<String>): FloatArray {
            val values = parts.drop(1).take(3).map { it.toFloatOrNull() ?: throw IllegalArgumentException("Bad domain") }
            require(values.size == 3) { "Bad domain" }
            return values.toFloatArray()
        }
    }
}
// 8SIX <--
