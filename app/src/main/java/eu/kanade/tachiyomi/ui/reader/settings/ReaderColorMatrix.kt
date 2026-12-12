package eu.kanade.tachiyomi.ui.reader.settings

// 8SIX -->

/**
 * The reader's page filters as one 4x5 color matrix (Android's ColorMatrix layout, offsets in
 * 0..255), so any combination costs a single pass of the hardware layer already used for
 * grayscale and inverted colors.
 */
object ReaderColorMatrix {
    const val PRESET_NONE = 0
    const val PRESET_SEPIA = 1
    const val PRESET_WARM = 2
    const val PRESET_COOL = 3

    /** Dark backgrounds with the page's own hues: brightness inverted, then hue turned back. */
    const val PRESET_DARK_PAGES = 4

    /** Contrast slider range, in percent either way. */
    const val CONTRAST_MIN = -50
    const val CONTRAST_MAX = 50

    private val IDENTITY =
        floatArrayOf(
            1f,
            0f,
            0f,
            0f,
            0f,
            0f,
            1f,
            0f,
            0f,
            0f,
            0f,
            0f,
            1f,
            0f,
            0f,
            0f,
            0f,
            0f,
            1f,
            0f,
        )

    private fun rgb(
        rr: Float,
        rg: Float,
        rb: Float,
        gr: Float,
        gg: Float,
        gb: Float,
        br: Float,
        bg: Float,
        bb: Float,
        offset: Float = 0f,
    ) = floatArrayOf(
        rr,
        rg,
        rb,
        0f,
        offset,
        gr,
        gg,
        gb,
        0f,
        offset,
        br,
        bg,
        bb,
        0f,
        offset,
        0f,
        0f,
        0f,
        1f,
        0f,
    )

    private val GRAYSCALE = rgb(0.213f, 0.715f, 0.072f, 0.213f, 0.715f, 0.072f, 0.213f, 0.715f, 0.072f)
    private val INVERT = rgb(-1f, 0f, 0f, 0f, -1f, 0f, 0f, 0f, -1f, offset = 255f)

    // Hue turned 180 degrees around the luminance axis, which keeps brightness
    private val HUE_180 =
        rgb(
            -0.574f,
            1.430f,
            0.144f,
            0.426f,
            0.430f,
            0.144f,
            0.426f,
            1.430f,
            -0.856f,
        )

    private fun preset(preset: Int): FloatArray? =
        when (preset) {
            PRESET_SEPIA -> rgb(0.393f, 0.769f, 0.189f, 0.349f, 0.686f, 0.168f, 0.272f, 0.534f, 0.131f)
            PRESET_WARM -> rgb(1f, 0f, 0f, 0f, 0.95f, 0f, 0f, 0f, 0.82f)
            PRESET_COOL -> rgb(0.88f, 0f, 0f, 0f, 0.95f, 0f, 0f, 0f, 1f)
            PRESET_DARK_PAGES -> multiply(HUE_180, INVERT)
            else -> null
        }

    private fun contrast(percent: Int): FloatArray? {
        if (percent == 0) return null
        val scale = 1f + percent.coerceIn(CONTRAST_MIN, CONTRAST_MAX) / 100f
        return rgb(scale, 0f, 0f, 0f, scale, 0f, 0f, 0f, scale, offset = 128f * (1f - scale))
    }

    /** Whether any filter is on; with none, the page is drawn without a layer paint at all. */
    fun isActive(
        grayscale: Boolean,
        inverted: Boolean,
        preset: Int,
        contrast: Int,
    ) = grayscale || inverted || preset(preset) != null || contrast != 0

    /**
     * Applied in this order: grayscale, preset, contrast, then inversion (which existed before and
     * stays last so it still inverts what is shown).
     */
    fun build(
        grayscale: Boolean,
        inverted: Boolean,
        preset: Int,
        contrast: Int,
    ): FloatArray {
        var result = IDENTITY
        listOfNotNull(GRAYSCALE.takeIf { grayscale }, preset(preset), contrast(contrast), INVERT.takeIf { inverted })
            .forEach { result = multiply(it, result) }
        return result
    }

    /** [a] after [b], as ColorMatrix.setConcat(a, b) does. */
    fun multiply(
        a: FloatArray,
        b: FloatArray,
    ): FloatArray {
        val out = FloatArray(20)
        for (row in 0 until 4) {
            for (col in 0 until 5) {
                var value = if (col == 4) a[row * 5 + 4] else 0f
                for (k in 0 until 4) value += a[row * 5 + k] * b[k * 5 + col]
                out[row * 5 + col] = value
            }
        }
        return out
    }

    /** One pixel through [matrix], clamped like the GPU does. For tests. */
    fun apply(
        matrix: FloatArray,
        r: Float,
        g: Float,
        b: Float,
    ): FloatArray =
        FloatArray(3) { row ->
            (matrix[row * 5] * r + matrix[row * 5 + 1] * g + matrix[row * 5 + 2] * b + matrix[row * 5 + 4]).coerceIn(0f, 255f)
        }
}
// 8SIX <--
