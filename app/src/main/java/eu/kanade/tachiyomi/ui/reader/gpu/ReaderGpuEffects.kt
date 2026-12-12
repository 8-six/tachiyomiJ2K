package eu.kanade.tachiyomi.ui.reader.gpu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import timber.log.Timber
import java.io.File

// 8SIX -->

/**
 * Page effects that run as GPU shaders (AGSL) on the layer the reader already draws into, on Android 13+. They are
 * drawn by the system renderer, so on devices where it uses Vulkan they run on Vulkan, and a lost GPU context is
 * recovered by the system. Each one costs a few texture reads per screen pixel, and none when it is off.
 *
 * - Sharpening: contrast-adaptive sharpening (AMD FidelityFX CAS), in screen pixels, so it sharpens downscaled
 *   pages without halos on hard lines.
 * - The reader's color matrix (grayscale, inverted colors, presets, contrast) while a shader is on.
 * - Color LUT: a `.cube` 3D lookup table, sampled with filtering between its entries.
 *
 * All of them run in one generated shader, compiled once per combination.
 */
object ReaderGpuEffects {
    val isSupported get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    private const val SHARPEN = 1
    private const val MATRIX = 2
    private const val LUT = 4

    /**
     * The AGSL source for one pass that does every effect in [flags]: sharpening first, on the page as drawn, then the
     * color matrix, then the LUT, so the color grading comes last. One pass reads the screen once instead of once per
     * effect, with no texture in between, and the effects that are off aren't in the shader at all.
     */
    internal fun shaderSource(flags: Int): String =
        buildString {
            appendLine("uniform shader content;")
            if (flags and SHARPEN != 0) appendLine("uniform float amount;")
            if (flags and MATRIX != 0) appendLine("uniform float4x4 matrix;\nuniform float4 offset;")
            if (flags and LUT != 0) appendLine("uniform shader lut;\nuniform float size;")
            appendLine("half4 main(float2 p) {")
            appendLine("    half4 c = content.eval(p);")
            if (flags and SHARPEN != 0) {
                // Contrast-adaptive sharpening (AMD FidelityFX CAS) over the 4 neighbours
                appendLine(
                    """
                    half3 n = content.eval(p + float2(0.0, -1.0)).rgb;
                    half3 s = content.eval(p + float2(0.0, 1.0)).rgb;
                    half3 w = content.eval(p + float2(-1.0, 0.0)).rgb;
                    half3 e = content.eval(p + float2(1.0, 0.0)).rgb;
                    half3 mn = min(c.rgb, min(min(n, s), min(w, e)));
                    half3 mx = max(c.rgb, max(max(n, s), max(w, e)));
                    half3 amp = sqrt(clamp(min(mn, half3(1.0) - mx) / max(mx, half3(0.0001)), 0.0, 1.0));
                    half3 weight = amp * half(-1.0 / mix(8.0, 5.0, amount));
                    c.rgb = clamp((c.rgb + (n + s + w + e) * weight) / (half3(1.0) + 4.0 * weight), 0.0, 1.0);
                    """.trimIndent().prependIndent("    "),
                )
            }
            if (flags and MATRIX != 0) {
                // Android's color matrices work on unpremultiplied colors
                appendLine(
                    """
                    float4 u = float4(c.a > 0.0 ? float3(c.rgb) / float(c.a) : float3(0.0), float(c.a));
                    u = clamp(matrix * u + offset, 0.0, 1.0);
                    c = half4(half3(u.rgb * u.a), half(u.a));
                    """.trimIndent().prependIndent("    "),
                )
            }
            if (flags and LUT != 0) {
                // The LUT is a strip of size slices, blue picking the slice; linear filtering does red and green
                appendLine(
                    """
                    float3 rgb = clamp(float3(c.rgb), 0.0, 1.0) * (size - 1.0);
                    float b0 = floor(rgb.b);
                    float b1 = min(b0 + 1.0, size - 1.0);
                    float2 cell = float2(rgb.r + 0.5, rgb.g + 0.5);
                    half3 low = lut.eval(float2(b0 * size, 0.0) + cell).rgb;
                    half3 high = lut.eval(float2(b1 * size, 0.0) + cell).rgb;
                    c.rgb = mix(low, high, half(rgb.b - b0));
                    """.trimIndent().prependIndent("    "),
                )
            }
            appendLine("    return c;")
            append("}")
        }

    /**
     * A 4x5 color matrix (rows R, G, B, A; offsets in 0..255) as a column-major 4x4 matrix and an offset in 0..1, as
     * the shader takes them.
     */
    internal fun matrixUniforms(colorMatrix: FloatArray): Pair<FloatArray, FloatArray> {
        val matrix = FloatArray(16)
        for (column in 0 until 4) {
            for (row in 0 until 4) matrix[column * 4 + row] = colorMatrix[row * 5 + column]
        }
        val offset = FloatArray(4) { row -> colorMatrix[row * 5 + 4] / 255f }
        return matrix to offset
    }

    /** Compiled shaders by their effects, so moving a slider only changes uniforms instead of compiling again. */
    private val shaders = HashMap<Int, Any>()

    /** The LUT texture each cached shader was given, to give it again only when the LUT changes. */
    private val shaderLuts = HashMap<Int, Bitmap>()

    /** The LUT in use, kept so its texture isn't rebuilt each time an effect changes. */
    private var lutCache: Pair<String, Pair<Bitmap, Int>>? = null

    /** Where the chosen `.cube` file is copied, so it keeps working if the original moves. */
    fun lutFile(context: Context) = File(context.filesDir, "reader_lut.cube")

    /**
     * The effect for the current settings, or null for none: sharpening, then [colorMatrix] (a 4x5 [ColorMatrix]
     * array), then the LUT, in a single shader pass.
     *
     * @param sharpen 0..100.
     */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun build(
        context: Context,
        colorMatrix: FloatArray?,
        lutEnabled: Boolean,
        sharpen: Int,
    ): RenderEffect? {
        val lut = if (lutEnabled) lutTexture(context) else null
        var flags = 0
        if (sharpen > 0) flags = flags or SHARPEN
        if (colorMatrix != null) flags = flags or MATRIX
        if (lut != null) flags = flags or LUT
        if (flags == 0) return null
        // A color matrix alone needs no shader
        if (flags == MATRIX) return RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(ColorMatrix(colorMatrix)))

        val shader = shaders.getOrPut(flags) { RuntimeShader(shaderSource(flags)) } as RuntimeShader
        if (sharpen > 0) shader.setFloatUniform("amount", sharpen.coerceIn(0, 100) / 100f)
        if (colorMatrix != null) {
            val (matrix, offset) = matrixUniforms(colorMatrix)
            shader.setFloatUniform("matrix", matrix)
            shader.setFloatUniform("offset", offset)
        }
        if (lut != null) {
            val (bitmap, size) = lut
            if (shaderLuts[flags] !== bitmap) {
                val texture =
                    BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                        filterMode = BitmapShader.FILTER_MODE_LINEAR
                    }
                shader.setInputShader("lut", texture)
                shaderLuts[flags] = bitmap
            }
            shader.setFloatUniform("size", size.toFloat())
        }
        // The effect takes the uniforms as they are now, so the shader can be reused for the next one
        return RenderEffect.createRuntimeShaderEffect(shader, "content")
    }

    private fun lutTexture(context: Context): Pair<Bitmap, Int>? {
        val file = lutFile(context)
        if (!file.exists()) return null
        val stamp = "${file.length()}:${file.lastModified()}"
        lutCache?.takeIf { it.first == stamp }?.let { return it.second }
        return try {
            val lut = CubeLut.parse(file.readText())
            val bitmap = Bitmap.createBitmap(lut.toStripPixels(), lut.size * lut.size, lut.size, Bitmap.Config.ARGB_8888)
            (bitmap to lut.size).also { lutCache = stamp to it }
        } catch (e: Exception) {
            Timber.w(e, "Could not read the reader LUT")
            null
        }
    }
}
// 8SIX <--
