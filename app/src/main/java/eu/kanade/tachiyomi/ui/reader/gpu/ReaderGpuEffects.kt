package eu.kanade.tachiyomi.ui.reader.gpu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.ColorFilter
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
 * - Color LUT: a `.cube` 3D lookup table, sampled with filtering between its entries.
 */
object ReaderGpuEffects {
    val isSupported get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    private const val SHARPEN_SHADER = """
        uniform shader content;
        uniform float amount;
        half4 main(float2 p) {
            half4 c = content.eval(p);
            half3 n = content.eval(p + float2(0.0, -1.0)).rgb;
            half3 s = content.eval(p + float2(0.0, 1.0)).rgb;
            half3 w = content.eval(p + float2(-1.0, 0.0)).rgb;
            half3 e = content.eval(p + float2(1.0, 0.0)).rgb;
            half3 mn = min(c.rgb, min(min(n, s), min(w, e)));
            half3 mx = max(c.rgb, max(max(n, s), max(w, e)));
            half3 amp = sqrt(clamp(min(mn, half3(1.0) - mx) / max(mx, half3(0.0001)), 0.0, 1.0));
            half peak = -1.0 / mix(8.0, 5.0, half(amount));
            half3 weight = amp * peak;
            half3 result = (c.rgb + (n + s + w + e) * weight) / (half3(1.0) + 4.0 * weight);
            return half4(clamp(result, 0.0, 1.0), c.a);
        }
    """

    private const val LUT_SHADER = """
        uniform shader content;
        uniform shader lut;
        uniform float size;
        half4 main(float2 p) {
            half4 c = content.eval(p);
            float3 rgb = clamp(float3(c.rgb), 0.0, 1.0) * (size - 1.0);
            float b0 = floor(rgb.b);
            float b1 = min(b0 + 1.0, size - 1.0);
            float2 cell = float2(rgb.r + 0.5, rgb.g + 0.5);
            half3 low = lut.eval(float2(b0 * size, 0.0) + cell).rgb;
            half3 high = lut.eval(float2(b1 * size, 0.0) + cell).rgb;
            return half4(mix(low, high, half(rgb.b - b0)), c.a);
        }
    """

    /** The LUT in use, kept so its texture isn't rebuilt each time an effect changes. */
    private var lutCache: Pair<String, Pair<Bitmap, Int>>? = null

    /** Where the chosen `.cube` file is copied, so it keeps working if the original moves. */
    fun lutFile(context: Context) = File(context.filesDir, "reader_lut.cube")

    /**
     * The effect for the current settings, or null for none: the color filter first, then the LUT, then sharpening.
     *
     * @param sharpen 0..100.
     */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun build(
        context: Context,
        colorFilter: ColorFilter?,
        lutEnabled: Boolean,
        sharpen: Int,
    ): RenderEffect? {
        var effect: RenderEffect? = colorFilter?.let { RenderEffect.createColorFilterEffect(it) }
        if (lutEnabled) {
            lutShader(context)?.let { shader -> effect = chain(RenderEffect.createRuntimeShaderEffect(shader, "content"), effect) }
        }
        if (sharpen > 0) {
            val shader = RuntimeShader(SHARPEN_SHADER).apply { setFloatUniform("amount", sharpen.coerceIn(0, 100) / 100f) }
            effect = chain(RenderEffect.createRuntimeShaderEffect(shader, "content"), effect)
        }
        return effect
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun chain(
        outer: RenderEffect,
        inner: RenderEffect?,
    ) = if (inner == null) outer else RenderEffect.createChainEffect(outer, inner)

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun lutShader(context: Context): RuntimeShader? {
        val (bitmap, size) = lutTexture(context) ?: return null
        val texture =
            BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                filterMode = BitmapShader.FILTER_MODE_LINEAR
            }
        return RuntimeShader(LUT_SHADER).apply {
            setInputShader("lut", texture)
            setFloatUniform("size", size.toFloat())
        }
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
