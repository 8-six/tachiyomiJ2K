package eu.kanade.tachiyomi.feature.reader.manga.components

import eu.kanade.tachiyomi.feature.reader.manga.state.PageEffects

/**
 * J2K's page shader (AGSL) as one pass: sharpening first, on the page as drawn, then the colour matrix, then the LUT,
 * so the colour grading comes last. The effects that are off are left out of the source.
 */
internal object PageShader {
    const val SHARPEN = 1
    const val MATRIX = 2
    const val LUT = 4

    const val CONTENT = "content"
    const val AMOUNT = "amount"
    const val COLOR_MATRIX = "colorMatrix"
    const val COLOR_OFFSET = "colorOffset"
    const val LUT_TEXTURE = "lut"
    const val LUT_SIZE = "lutSize"

    private const val MATRIX_SIDE = 4
    private const val MATRIX_COLUMNS = 5
    private const val CHANNEL_MAX = 255f

    // Contrast-adaptive sharpening (AMD FidelityFX CAS) over the 4 neighbours, in screen pixels, so downscaled pages
    // sharpen without halos on hard lines.
    private val SHARPEN_PASS =
        pass(
            "half3 n = $CONTENT.eval(p + float2(0.0, -1.0)).rgb;",
            "half3 s = $CONTENT.eval(p + float2(0.0, 1.0)).rgb;",
            "half3 w = $CONTENT.eval(p + float2(-1.0, 0.0)).rgb;",
            "half3 e = $CONTENT.eval(p + float2(1.0, 0.0)).rgb;",
            "half3 mn = min(c.rgb, min(min(n, s), min(w, e)));",
            "half3 mx = max(c.rgb, max(max(n, s), max(w, e)));",
            "half3 amp = sqrt(clamp(min(mn, half3(1.0) - mx) / max(mx, half3(0.0001)), 0.0, 1.0));",
            "half3 weight = amp * half(-1.0 / mix(8.0, 5.0, $AMOUNT));",
            "c.rgb = clamp((c.rgb + (n + s + w + e) * weight) / (half3(1.0) + 4.0 * weight), 0.0, 1.0);",
        )

    // Android's colour matrices work on unpremultiplied colours.
    private val MATRIX_PASS =
        pass(
            "float4 u = float4(c.a > 0.0 ? float3(c.rgb) / float(c.a) : float3(0.0), float(c.a));",
            "u = clamp($COLOR_MATRIX * u + $COLOR_OFFSET, 0.0, 1.0);",
            "c = half4(half3(u.rgb * u.a), half(u.a));",
        )

    // The LUT is a strip of size squares, blue picking the square; linear filtering blends red and green.
    private val LUT_PASS =
        pass(
            "float3 rgb = clamp(float3(c.rgb), 0.0, 1.0) * ($LUT_SIZE - 1.0);",
            "float b0 = floor(rgb.b);",
            "float b1 = min(b0 + 1.0, $LUT_SIZE - 1.0);",
            "float2 cell = float2(rgb.r + 0.5, rgb.g + 0.5);",
            "half3 low = $LUT_TEXTURE.eval(float2(b0 * $LUT_SIZE, 0.0) + cell).rgb;",
            "half3 high = $LUT_TEXTURE.eval(float2(b1 * $LUT_SIZE, 0.0) + cell).rgb;",
            "c.rgb = mix(low, high, half(rgb.b - b0));",
        )

    fun flags(effects: PageEffects): Int {
        var flags = 0

        if (effects.sharpen > 0f) flags = flags or SHARPEN

        if (effects.colorMatrix != null) flags = flags or MATRIX

        if (effects.lut != null) flags = flags or LUT

        return flags
    }

    fun source(flags: Int): String =
        buildString {
            appendLine("uniform shader $CONTENT;")

            if (flags and SHARPEN != 0) appendLine("uniform float $AMOUNT;")

            if (flags and MATRIX != 0) appendLine("uniform float4x4 $COLOR_MATRIX;\nuniform float4 $COLOR_OFFSET;")

            if (flags and LUT != 0) appendLine("uniform shader $LUT_TEXTURE;\nuniform float $LUT_SIZE;")

            appendLine("half4 main(float2 p) {")
            appendLine("    half4 c = $CONTENT.eval(p);")

            if (flags and SHARPEN != 0) append(SHARPEN_PASS)

            if (flags and MATRIX != 0) append(MATRIX_PASS)

            if (flags and LUT != 0) append(LUT_PASS)

            appendLine("    return c;")
            append("}")
        }

    /**
     * A 4x5 colour matrix (rows R, G, B, A; offsets in 0..255) as the shader takes it: a column-major 4x4 matrix and
     * an offset in 0..1.
     */
    fun matrixUniforms(colorMatrix: FloatArray): Pair<FloatArray, FloatArray> {
        val matrix =
            FloatArray(MATRIX_SIDE * MATRIX_SIDE) { index ->
                val column = index / MATRIX_SIDE
                val row = index % MATRIX_SIDE

                colorMatrix[row * MATRIX_COLUMNS + column]
            }

        val offset = FloatArray(MATRIX_SIDE) { row -> colorMatrix[row * MATRIX_COLUMNS + MATRIX_SIDE] / CHANNEL_MAX }

        return matrix to offset
    }

    // One line of the main function per entry, indented as the lines around it.
    private fun pass(vararg lines: String): String = lines.joinToString(separator = "") { line -> "    $line\n" }
}
