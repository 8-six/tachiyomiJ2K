package eu.kanade.tachiyomi.feature.reader.manga.components

import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.util.Log
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import eu.kanade.tachiyomi.feature.reader.manga.state.PageEffects
import android.graphics.RenderEffect as AndroidRenderEffect

/** J2K's page shaders use AGSL, which Android 13 added. */
@get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
internal val isPageShaderSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/**
 * The shader pass for [effects], or null when they need none, the device has no AGSL or the shader could not be
 * built. Pass the same [effects] instance while the settings are unchanged, so no new effect is made.
 */
@Composable
internal fun rememberPageRenderEffect(effects: PageEffects): RenderEffect? =
    if (isPageShaderSupported) rememberShaderEffect(effects) else null

// Shaders are compiled once per combination of effects and reused, so moving a slider only sets new uniforms.
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun rememberShaderEffect(effects: PageEffects): RenderEffect? {
    val shaders = remember { PageShaders() }

    return remember(shaders, effects) { if (effects.isShaderNeeded) shaders.effect(effects) else null }
}

/** Draws the reader under [effect] in one layer, or with no layer at all when there is none. */
internal fun Modifier.pageRenderEffect(effect: RenderEffect?): Modifier =
    if (effect == null) this else graphicsLayer { renderEffect = effect }

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class PageShaders {
    private val compiled = HashMap<Int, RuntimeShader>()
    private var lutTexture: Pair<ImageBitmap, BitmapShader>? = null

    fun effect(effects: PageEffects): RenderEffect? {
        val flags = PageShader.flags(effects)
        val shader =
            try {
                compiled.getOrPut(flags) { RuntimeShader(PageShader.source(flags)) }
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "The page shader did not compile", error)

                return null
            }

        shader.setUniforms(effects)

        // The effect keeps the uniforms it was made with, so the shader can be reused for the next one.
        return AndroidRenderEffect.createRuntimeShaderEffect(shader, PageShader.CONTENT).asComposeRenderEffect()
    }

    private fun RuntimeShader.setUniforms(effects: PageEffects) {
        if (effects.sharpen > 0f) setFloatUniform(PageShader.AMOUNT, effects.sharpen)

        effects.colorMatrix?.let { matrix ->
            val (columns, offset) = PageShader.matrixUniforms(matrix.values)

            setFloatUniform(PageShader.COLOR_MATRIX, columns)
            setFloatUniform(PageShader.COLOR_OFFSET, offset)
        }

        effects.lut?.let { lut ->
            setInputShader(PageShader.LUT_TEXTURE, texture(lut.texture))
            setFloatUniform(PageShader.LUT_SIZE, lut.size.toFloat())
        }
    }

    private fun texture(image: ImageBitmap): BitmapShader =
        lutTexture?.takeIf { (cached, _) -> cached === image }?.second
            ?: BitmapShader(image.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                .apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }
                .also { shader -> lutTexture = image to shader }

    private companion object {
        const val TAG = "PageShaders"
    }
}
