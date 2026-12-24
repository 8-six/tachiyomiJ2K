package eu.kanade.tachiyomi.core.ui.cover

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.pow
import android.graphics.Color as AndroidColor

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class CoverPaletteTest {
    private val lightFallback = lightColorScheme()
    private val darkFallback = darkColorScheme()

    @Test
    fun `a synthetic bitmap produces an AA cover scheme in light`() {
        val bitmap = syntheticBitmap()

        val colors = CoverPalette.fromBitmap(bitmap = bitmap, fallback = lightFallback, dark = false)

        assertFalse(colors.isDark)
        assertTrue(colors.scheme.surface != lightFallback.surface)
        assertTrue(colors.scrim.alpha > 0f)
        assertSchemeContrast(label = "light bitmap", scheme = colors.scheme)
    }

    @Test
    fun `a synthetic bitmap produces an AA cover scheme in dark`() {
        val bitmap = syntheticBitmap()

        val colors = CoverPalette.fromBitmap(bitmap = bitmap, fallback = darkFallback, dark = true)

        assertTrue(colors.isDark)
        assertTrue(colors.scheme.surface != darkFallback.surface)
        assertSchemeContrast(label = "dark bitmap", scheme = colors.scheme)
    }

    @Test
    fun `every hue gives an accent that reads as text on the sheets`() {
        for (hue in 0 until 360 step 15) {
            val accent = Color.hsl(hue = hue.toFloat(), saturation = 0.8f, lightness = 0.45f)

            for (isDark in listOf(false, true)) {
                val fallback = if (isDark) darkFallback else lightFallback
                val scheme = CoverPalette.fromAccentColor(accent = accent, fallback = fallback, dark = isDark).scheme

                for (color in listOf(scheme.primary, scheme.secondary, scheme.tertiary)) {
                    val contrast =
                        ColorUtils.calculateContrast(color.toArgb(), scheme.surfaceContainerHighest.toArgb())

                    assertTrue("hue $hue, dark $isDark: $contrast", contrast >= 4.45)
                }
            }
        }
    }

    @Test
    fun `the accent of a bitmap is the color its scheme builds on`() {
        val bitmap = syntheticBitmap()
        val accent = CoverPalette.accentOf(bitmap)

        val fromAccent =
            CoverPalette.fromAccentColor(accent = Color(checkNotNull(accent)), fallback = lightFallback, dark = false)
        val fromBitmap = CoverPalette.fromBitmap(bitmap = bitmap, fallback = lightFallback, dark = false)

        assertEquals(fromBitmap.scheme.primary, fromAccent.scheme.primary)
    }

    @Test
    fun `swatches select an accent and empty swatches fall back to the theme`() {
        val swatch = Palette.Swatch(AndroidColor.rgb(30, 120, 220), 100)

        val fromSwatch = CoverPalette.fromSwatch(swatch = swatch, fallback = lightFallback, dark = false)
        val fromSwatches = CoverPalette.fromSwatches(swatches = listOf(swatch), fallback = lightFallback, dark = false)
        val fallback = CoverPalette.fromSwatches(swatches = emptyList(), fallback = darkFallback, dark = true)

        assertEquals(fromSwatch.scheme.primary, fromSwatches.scheme.primary)
        assertEquals(fromSwatch.scheme.surface, fromSwatches.scheme.surface)
        assertEquals(fromSwatch.scrim, fromSwatches.scrim)
        assertEquals(fromSwatch.isDark, fromSwatches.isDark)
        assertTrue(fromSwatch.scheme.primary != lightFallback.primary)
        assertEquals(darkFallback, fallback.scheme)
        assertTrue(fallback.isDark)
        assertEquals(CoverPalette.scrim(dark = true), fallback.scrim)
    }

    @Test
    fun `accent colors derive AA schemes in light and dark`() {
        val accents =
            listOf(
                AndroidColor.rgb(230, 80, 0),
                AndroidColor.rgb(20, 150, 70),
                AndroidColor.rgb(30, 100, 230),
                AndroidColor.rgb(240, 200, 20),
                AndroidColor.rgb(130, 60, 180),
                AndroidColor.rgb(128, 128, 128),
            )

        accents.forEach { rgb ->
            val accent = Color(rgb)
            val light = CoverPalette.fromAccentColor(accent = accent, fallback = lightFallback, dark = false)
            val dark = CoverPalette.fromAccentColor(accent = accent, fallback = darkFallback, dark = true)

            assertSchemeContrast(label = "light $rgb", scheme = light.scheme)
            assertSchemeContrast(label = "dark $rgb", scheme = dark.scheme)
        }
    }

    @Test
    fun `a selection keeps the hue of the cover and is calmer than its accent`() {
        val accent = Color(AndroidColor.rgb(20, 150, 200))

        listOf(lightFallback to false, darkFallback to true).forEach { (fallback, isDark) ->
            val scheme = CoverPalette.fromAccentColor(accent = accent, fallback = fallback, dark = isDark).scheme
            val (accentHue, accentSaturation) = hueAndSaturation(scheme.primaryContainer)
            val (hue, saturation) = hueAndSaturation(scheme.secondaryContainer)

            assertEquals(accentHue, hue, HUE_TOLERANCE)
            assertTrue(saturation < accentSaturation)
        }
    }

    private fun hueAndSaturation(color: Color): Pair<Float, Float> {
        val hsl = FloatArray(3)

        ColorUtils.colorToHSL(color.toArgb(), hsl)

        return hsl[0] to hsl[1]
    }

    @Test
    fun `dark scrim is stronger than the light scrim`() {
        assertTrue(CoverPalette.scrim(dark = true).alpha > CoverPalette.scrim(dark = false).alpha)
    }

    private fun syntheticBitmap(): Bitmap {
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint()

        paint.color = AndroidColor.rgb(230, 80, 0)
        canvas.drawRect(0f, 0f, 32f, 64f, paint)
        paint.color = AndroidColor.rgb(30, 100, 230)
        canvas.drawRect(32f, 0f, 64f, 64f, paint)

        return bitmap
    }

    private fun assertSchemeContrast(
        label: String,
        scheme: ColorScheme,
    ) {
        contrastPairs(scheme).forEach { pair ->
            val ratio = contrastRatio(first = pair.foreground, second = pair.background)

            assertTrue("$label ${pair.role} contrast is $ratio", ratio >= AA_TEXT)
        }

        assertTrue(
            "$label outline contrast",
            contrastRatio(first = scheme.outline, second = scheme.surface) >= AA_GRAPHICS,
        )
    }

    private fun contrastPairs(scheme: ColorScheme): List<ContrastPair> =
        accentPairs(scheme) + surfacePairs(scheme) + containerPairs(scheme) + edgeSurfacePairs(scheme)

    private fun accentPairs(scheme: ColorScheme): List<ContrastPair> =
        listOf(
            ContrastPair(role = "primary/onPrimary", foreground = scheme.primary, background = scheme.onPrimary),
            ContrastPair(
                role = "primaryContainer/onPrimaryContainer",
                foreground = scheme.primaryContainer,
                background = scheme.onPrimaryContainer,
            ),
            ContrastPair(
                role = "secondary/onSecondary",
                foreground = scheme.secondary,
                background = scheme.onSecondary,
            ),
            ContrastPair(
                role = "secondaryContainer/onSecondaryContainer",
                foreground = scheme.secondaryContainer,
                background = scheme.onSecondaryContainer,
            ),
            ContrastPair(role = "tertiary/onTertiary", foreground = scheme.tertiary, background = scheme.onTertiary),
            ContrastPair(
                role = "tertiaryContainer/onTertiaryContainer",
                foreground = scheme.tertiaryContainer,
                background = scheme.onTertiaryContainer,
            ),
            ContrastPair(
                role = "error/onError",
                foreground = scheme.error,
                background = scheme.onError,
            ),
            ContrastPair(
                role = "errorContainer/onErrorContainer",
                foreground = scheme.errorContainer,
                background = scheme.onErrorContainer,
            ),
        )

    private fun surfacePairs(scheme: ColorScheme): List<ContrastPair> =
        listOf(
            ContrastPair(
                role = "background/onBackground",
                foreground = scheme.background,
                background = scheme.onBackground,
            ),
            ContrastPair(role = "surface/onSurface", foreground = scheme.surface, background = scheme.onSurface),
            ContrastPair(
                role = "surface/onSurfaceVariant",
                foreground = scheme.surface,
                background = scheme.onSurfaceVariant,
            ),
            ContrastPair(
                role = "surfaceVariant/onSurfaceVariant",
                foreground = scheme.surfaceVariant,
                background = scheme.onSurfaceVariant,
            ),
            ContrastPair(
                role = "inverseSurface/inverseOnSurface",
                foreground = scheme.inverseSurface,
                background = scheme.inverseOnSurface,
            ),
            ContrastPair(
                role = "inverseSurface/inversePrimary",
                foreground = scheme.inverseSurface,
                background = scheme.inversePrimary,
            ),
        )

    private fun containerPairs(scheme: ColorScheme): List<ContrastPair> =
        listOf(
            ContrastPair(
                role = "surfaceContainerLowest/onSurface",
                foreground = scheme.surfaceContainerLowest,
                background = scheme.onSurface,
            ),
            ContrastPair(
                role = "surfaceContainerLowest/onSurfaceVariant",
                foreground = scheme.surfaceContainerLowest,
                background = scheme.onSurfaceVariant,
            ),
            ContrastPair(
                role = "surfaceContainerLow/onSurface",
                foreground = scheme.surfaceContainerLow,
                background = scheme.onSurface,
            ),
            ContrastPair(
                role = "surfaceContainerLow/onSurfaceVariant",
                foreground = scheme.surfaceContainerLow,
                background = scheme.onSurfaceVariant,
            ),
            ContrastPair(
                role = "surfaceContainer/onSurface",
                foreground = scheme.surfaceContainer,
                background = scheme.onSurface,
            ),
            ContrastPair(
                role = "surfaceContainer/onSurfaceVariant",
                foreground = scheme.surfaceContainer,
                background = scheme.onSurfaceVariant,
            ),
            ContrastPair(
                role = "surfaceContainerHigh/onSurface",
                foreground = scheme.surfaceContainerHigh,
                background = scheme.onSurface,
            ),
            ContrastPair(
                role = "surfaceContainerHigh/onSurfaceVariant",
                foreground = scheme.surfaceContainerHigh,
                background = scheme.onSurfaceVariant,
            ),
        )

    private fun edgeSurfacePairs(scheme: ColorScheme): List<ContrastPair> =
        listOf(
            ContrastPair(
                role = "surfaceContainerHighest/onSurface",
                foreground = scheme.surfaceContainerHighest,
                background = scheme.onSurface,
            ),
            ContrastPair(
                role = "surfaceContainerHighest/onSurfaceVariant",
                foreground = scheme.surfaceContainerHighest,
                background = scheme.onSurfaceVariant,
            ),
            ContrastPair(
                role = "surfaceDim/onSurface",
                foreground = scheme.surfaceDim,
                background = scheme.onSurface,
            ),
            ContrastPair(
                role = "surfaceDim/onSurfaceVariant",
                foreground = scheme.surfaceDim,
                background = scheme.onSurfaceVariant,
            ),
            ContrastPair(
                role = "surfaceBright/onSurface",
                foreground = scheme.surfaceBright,
                background = scheme.onSurface,
            ),
            ContrastPair(
                role = "surfaceBright/onSurfaceVariant",
                foreground = scheme.surfaceBright,
                background = scheme.onSurfaceVariant,
            ),
        )

    private fun contrastRatio(
        first: Color,
        second: Color,
    ): Double {
        val firstLuminance = luminance(color = first)
        val secondLuminance = luminance(color = second)
        val lighter = maxOf(a = firstLuminance, b = secondLuminance)
        val darker = minOf(a = firstLuminance, b = secondLuminance)

        return (lighter + BASE) / (darker + BASE)
    }

    private fun luminance(color: Color): Double =
        LUMINANCE_RED * linear(channel = color.red.toDouble()) +
            LUMINANCE_GREEN * linear(channel = color.green.toDouble()) +
            LUMINANCE_BLUE * linear(channel = color.blue.toDouble())

    private fun linear(channel: Double): Double =
        if (channel <= LINEAR_THRESHOLD) {
            channel / LINEAR_DIVISOR
        } else {
            ((channel + GAMMA_OFFSET) / GAMMA_DIVISOR).pow(GAMMA)
        }

    private data class ContrastPair(
        val role: String,
        val foreground: Color,
        val background: Color,
    )

    private companion object {
        const val HUE_TOLERANCE = 4f
        const val AA_TEXT = 4.5
        const val AA_GRAPHICS = 3.0
        const val BASE = 0.05
        const val LINEAR_THRESHOLD = 0.03928
        const val LINEAR_DIVISOR = 12.92
        const val GAMMA_OFFSET = 0.055
        const val GAMMA_DIVISOR = 1.055
        const val GAMMA = 2.4
        const val LUMINANCE_RED = 0.2126
        const val LUMINANCE_GREEN = 0.7152
        const val LUMINANCE_BLUE = 0.0722
    }
}
