package eu.kanade.tachiyomi.feature.reader.manga.state

/**
 * J2K's page filters as 4x5 colour matrices in Android's layout (rows R, G, B, A; offsets in 0..255), so any
 * combination of them costs one filter on the page draw.
 */
internal object ReaderColorMatrix {
    /** J2K's contrast slider, in percent either way. */
    val CONTRAST_RANGE = -50..50

    private const val COLUMNS = 5
    private const val ROWS = 4
    private const val OFFSET = 4
    private const val ALPHA = 3
    private const val RGB = 3
    private const val CHANNEL_MAX = 255f
    private const val MID_GRAY = 128f
    private const val PERCENT = 100f

    // Luminance weights of J2K's grayscale matrix.
    private const val LUMA_RED = 0.213f
    private const val LUMA_GREEN = 0.715f
    private const val LUMA_BLUE = 0.072f

    private val IDENTITY = scale(red = 1f, green = 1f, blue = 1f)

    private val GRAYSCALE =
        rgb(
            weights =
                floatArrayOf(
                    LUMA_RED,
                    LUMA_GREEN,
                    LUMA_BLUE,
                    LUMA_RED,
                    LUMA_GREEN,
                    LUMA_BLUE,
                    LUMA_RED,
                    LUMA_GREEN,
                    LUMA_BLUE,
                ),
        )
    private val INVERT = scale(red = -1f, green = -1f, blue = -1f, offset = CHANNEL_MAX)

    // The hue turned 180 degrees around the luminance axis, which keeps the brightness.
    @Suppress("MagicNumber") // J2K's hue rotation coefficients.
    private val HUE_HALF_TURN =
        rgb(
            weights =
                floatArrayOf(
                    -0.574f,
                    1.430f,
                    0.144f,
                    0.426f,
                    0.430f,
                    0.144f,
                    0.426f,
                    1.430f,
                    -0.856f,
                ),
        )

    @Suppress("MagicNumber") // J2K's preset coefficients.
    private fun preset(preset: ColorPreset): FloatArray? =
        when (preset) {
            ColorPreset.NONE -> {
                null
            }

            ColorPreset.SEPIA -> {
                rgb(
                    weights =
                        floatArrayOf(
                            0.393f,
                            0.769f,
                            0.189f,
                            0.349f,
                            0.686f,
                            0.168f,
                            0.272f,
                            0.534f,
                            0.131f,
                        ),
                )
            }

            ColorPreset.WARM -> {
                scale(red = 1f, green = 0.95f, blue = 0.82f)
            }

            ColorPreset.COOL -> {
                scale(red = 0.88f, green = 0.95f, blue = 1f)
            }

            ColorPreset.DARK_PAGES -> {
                multiply(first = HUE_HALF_TURN, second = INVERT)
            }
        }

    private fun contrast(percent: Int): FloatArray? {
        if (percent == 0) return null

        val factor = 1f + percent.coerceIn(CONTRAST_RANGE) / PERCENT

        return scale(red = factor, green = factor, blue = factor, offset = MID_GRAY * (1f - factor))
    }

    /**
     * Grayscale, the preset, contrast, then inversion, J2K's order: inversion stays last so it still inverts what is
     * shown. Null when every filter is off, so the page draws without one.
     */
    fun build(
        isGrayscale: Boolean,
        isInverted: Boolean,
        preset: ColorPreset,
        contrast: Int,
    ): FloatArray? {
        val filters =
            listOfNotNull(
                GRAYSCALE.takeIf { isGrayscale },
                preset(preset),
                contrast(contrast),
                INVERT.takeIf { isInverted },
            )

        if (filters.isEmpty()) return null

        return filters.fold(IDENTITY) { result, filter -> multiply(first = filter, second = result) }
    }

    /** [first] applied after [second], as `ColorMatrix.setConcat(first, second)` does. */
    fun multiply(
        first: FloatArray,
        second: FloatArray,
    ): FloatArray =
        FloatArray(ROWS * COLUMNS) { index ->
            val row = index / COLUMNS
            val column = index % COLUMNS
            val sum = (0 until ROWS).sumOf { k -> (first[row * COLUMNS + k] * second[k * COLUMNS + column]).toDouble() }

            sum.toFloat() + if (column == OFFSET) first[row * COLUMNS + OFFSET] else 0f
        }

    /** One pixel in 0..255 through [matrix], clamped as the GPU does. */
    fun apply(
        matrix: FloatArray,
        pixel: FloatArray,
    ): FloatArray =
        FloatArray(size = 3) { row ->
            val sum = (0..2).sumOf { column -> (matrix[row * COLUMNS + column] * pixel[column]).toDouble() }

            (sum.toFloat() + matrix[row * COLUMNS + OFFSET]).coerceIn(minimumValue = 0f, maximumValue = CHANNEL_MAX)
        }

    private fun scale(
        red: Float,
        green: Float,
        blue: Float,
        offset: Float = 0f,
    ): FloatArray = rgb(weights = floatArrayOf(red, 0f, 0f, 0f, green, 0f, 0f, 0f, blue), offset = offset)

    // A 4x5 matrix from the 3x3 weights (row-major: what feeds red, green, blue) and one offset for all three.
    private fun rgb(
        weights: FloatArray,
        offset: Float = 0f,
    ): FloatArray =
        FloatArray(ROWS * COLUMNS) { index ->
            val row = index / COLUMNS
            val column = index % COLUMNS

            when {
                row == ALPHA -> if (column == ALPHA) 1f else 0f
                column == OFFSET -> offset
                column == ALPHA -> 0f
                else -> weights[row * RGB + column]
            }
        }
}
