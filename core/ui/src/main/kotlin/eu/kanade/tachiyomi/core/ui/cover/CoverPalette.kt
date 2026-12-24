package eu.kanade.tachiyomi.core.ui.cover

import android.graphics.Bitmap
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import kotlin.math.pow

private const val FULL_CIRCLE = 360f
private const val SIXTY = 60f
private const val TWO = 2f
private const val FOUR = 4f
private const val SIX = 6f
private const val HALF = 0.5f
private const val AA_TEXT = 4.5f
private const val AA_GRAPHICS = 3f
private const val BASE_LUMINANCE = 0.05f
private const val LINEAR_THRESHOLD = 0.03928f
private const val LINEAR_DIVISOR = 12.92f
private const val GAMMA_OFFSET = 0.055f
private const val GAMMA_DIVISOR = 1.055f
private const val GAMMA = 2.4f
private const val LUMINANCE_RED = 0.2126f
private const val LUMINANCE_GREEN = 0.7152f
private const val LUMINANCE_BLUE = 0.0722f

// As Material's own palettes: the secondary keeps the cover's hue and is only calmer, so a selection stays in color.
private const val SECONDARY_SATURATION_FACTOR = 0.45f
private const val TERTIARY_HUE_OFFSET = 60f
private const val VARIANT_SATURATION = 0.15f
private const val OUTLINE_SATURATION = 0.20f

private const val LIGHT_SCRIM_ALPHA = 0.48f
private const val DARK_SCRIM_ALPHA = 0.72f

private const val LIGHT_SURFACE_SATURATION_FACTOR = 0.10f
private const val LIGHT_SURFACE_LIGHTNESS = 0.97f
private const val LIGHT_SURFACE_LOWEST_LIGHTNESS = 0.995f
private const val LIGHT_SURFACE_LOW_LIGHTNESS = 0.95f
private const val LIGHT_SURFACE_CONTAINER_LIGHTNESS = 0.93f
private const val LIGHT_SURFACE_HIGH_LIGHTNESS = 0.91f
private const val LIGHT_SURFACE_HIGHEST_LIGHTNESS = 0.89f
private const val LIGHT_SURFACE_DIM_LIGHTNESS = 0.90f
private const val LIGHT_SURFACE_BRIGHT_LIGHTNESS = 0.99f
private const val LIGHT_VARIANT_LIGHTNESS = 0.30f
private const val LIGHT_OUTLINE_LIGHTNESS = 0.50f
private const val LIGHT_OUTLINE_VARIANT_LIGHTNESS = 0.75f
private const val ACCENT_LIGHTNESS_STEP = 0.02f
private const val LIGHT_PRIMARY_LIGHTNESS = 0.42f
private const val LIGHT_CONTAINER_LIGHTNESS = 0.88f
private const val LIGHT_INVERSE_SURFACE_LIGHTNESS = 0.15f
private const val LIGHT_INVERSE_PRIMARY_LIGHTNESS = 0.80f

private const val DARK_SURFACE_SATURATION_FACTOR = 0.18f
private const val DARK_SURFACE_LIGHTNESS = 0.08f
private const val DARK_SURFACE_LOWEST_LIGHTNESS = 0.05f
private const val DARK_SURFACE_LOW_LIGHTNESS = 0.11f
private const val DARK_SURFACE_CONTAINER_LIGHTNESS = 0.13f
private const val DARK_SURFACE_HIGH_LIGHTNESS = 0.17f
private const val DARK_SURFACE_HIGHEST_LIGHTNESS = 0.21f
private const val DARK_SURFACE_DIM_LIGHTNESS = 0.05f
private const val DARK_SURFACE_BRIGHT_LIGHTNESS = 0.30f
private const val DARK_VARIANT_LIGHTNESS = 0.80f
private const val DARK_OUTLINE_LIGHTNESS = 0.62f
private const val DARK_OUTLINE_VARIANT_LIGHTNESS = 0.35f
private const val DARK_PRIMARY_LIGHTNESS = 0.78f
private const val DARK_CONTAINER_LIGHTNESS = 0.28f
private const val DARK_INVERSE_SURFACE_LIGHTNESS = 0.92f
private const val DARK_INVERSE_PRIMARY_LIGHTNESS = 0.35f

@Suppress("TooManyFunctions") // Palette derivation, contrast math and HSL conversion share one color pipeline.
object CoverPalette {
    private data class SchemeTones(
        val isDark: Boolean,
        val surfaceSaturationFactor: Float,
        val surface: Float,
        val surfaceLowest: Float,
        val surfaceLow: Float,
        val surfaceContainer: Float,
        val surfaceHigh: Float,
        val surfaceHighest: Float,
        val surfaceDim: Float,
        val surfaceBright: Float,
        val variant: Float,
        val outline: Float,
        val outlineVariant: Float,
        val primary: Float,
        val container: Float,
        val inverseSurface: Float,
        val inversePrimary: Float,
    )

    private val LightTones =
        SchemeTones(
            isDark = false,
            surfaceSaturationFactor = LIGHT_SURFACE_SATURATION_FACTOR,
            surface = LIGHT_SURFACE_LIGHTNESS,
            surfaceLowest = LIGHT_SURFACE_LOWEST_LIGHTNESS,
            surfaceLow = LIGHT_SURFACE_LOW_LIGHTNESS,
            surfaceContainer = LIGHT_SURFACE_CONTAINER_LIGHTNESS,
            surfaceHigh = LIGHT_SURFACE_HIGH_LIGHTNESS,
            surfaceHighest = LIGHT_SURFACE_HIGHEST_LIGHTNESS,
            surfaceDim = LIGHT_SURFACE_DIM_LIGHTNESS,
            surfaceBright = LIGHT_SURFACE_BRIGHT_LIGHTNESS,
            variant = LIGHT_VARIANT_LIGHTNESS,
            outline = LIGHT_OUTLINE_LIGHTNESS,
            outlineVariant = LIGHT_OUTLINE_VARIANT_LIGHTNESS,
            primary = LIGHT_PRIMARY_LIGHTNESS,
            container = LIGHT_CONTAINER_LIGHTNESS,
            inverseSurface = LIGHT_INVERSE_SURFACE_LIGHTNESS,
            inversePrimary = LIGHT_INVERSE_PRIMARY_LIGHTNESS,
        )

    private val DarkTones =
        SchemeTones(
            isDark = true,
            surfaceSaturationFactor = DARK_SURFACE_SATURATION_FACTOR,
            surface = DARK_SURFACE_LIGHTNESS,
            surfaceLowest = DARK_SURFACE_LOWEST_LIGHTNESS,
            surfaceLow = DARK_SURFACE_LOW_LIGHTNESS,
            surfaceContainer = DARK_SURFACE_CONTAINER_LIGHTNESS,
            surfaceHigh = DARK_SURFACE_HIGH_LIGHTNESS,
            surfaceHighest = DARK_SURFACE_HIGHEST_LIGHTNESS,
            surfaceDim = DARK_SURFACE_DIM_LIGHTNESS,
            surfaceBright = DARK_SURFACE_BRIGHT_LIGHTNESS,
            variant = DARK_VARIANT_LIGHTNESS,
            outline = DARK_OUTLINE_LIGHTNESS,
            outlineVariant = DARK_OUTLINE_VARIANT_LIGHTNESS,
            primary = DARK_PRIMARY_LIGHTNESS,
            container = DARK_CONTAINER_LIGHTNESS,
            inverseSurface = DARK_INVERSE_SURFACE_LIGHTNESS,
            inversePrimary = DARK_INVERSE_PRIMARY_LIGHTNESS,
        )

    fun fromBitmap(
        bitmap: Bitmap,
        fallback: ColorScheme,
        dark: Boolean,
    ): CoverColors = fromPalette(palette = Palette.from(bitmap).generate(), fallback = fallback, dark = dark)

    fun fromPalette(
        palette: Palette,
        fallback: ColorScheme,
        dark: Boolean,
    ): CoverColors = fromSwatch(swatch = accentSwatch(palette), fallback = fallback, dark = dark)

    /** The cover's accent as an ARGB color, the one [fromBitmap] builds on, or null when the picture has none. */
    fun accentOf(bitmap: Bitmap): Int? = accentSwatch(Palette.from(bitmap).generate())?.rgb

    fun fromSwatches(
        swatches: List<Palette.Swatch>,
        fallback: ColorScheme,
        dark: Boolean,
    ): CoverColors = fromSwatch(swatch = swatches.maxByOrNull { it.population }, fallback = fallback, dark = dark)

    fun fromSwatch(
        swatch: Palette.Swatch?,
        fallback: ColorScheme,
        dark: Boolean,
    ): CoverColors =
        if (swatch == null) {
            fallback(fallback = fallback, dark = dark)
        } else {
            fromAccentColor(accent = Color(swatch.rgb), fallback = fallback, dark = dark)
        }

    fun fromAccentColor(
        accent: Color,
        fallback: ColorScheme,
        dark: Boolean,
    ): CoverColors {
        val accentHsl = hslOf(accent)

        return buildScheme(
            hue = accentHsl.hue,
            saturation = accentHsl.saturation,
            fallback = fallback,
            tones = if (dark) DarkTones else LightTones,
        )
    }

    fun fallback(
        fallback: ColorScheme,
        dark: Boolean,
    ): CoverColors = CoverColors(scheme = fallback, scrim = scrim(dark = dark), isDark = dark)

    fun scrim(dark: Boolean): Color = Color.Black.copy(alpha = if (dark) DARK_SCRIM_ALPHA else LIGHT_SCRIM_ALPHA)

    private fun accentSwatch(palette: Palette): Palette.Swatch? =
        palette.vibrantSwatch
            ?: palette.darkVibrantSwatch
            ?: palette.lightVibrantSwatch
            ?: palette.mutedSwatch
            ?: palette.darkMutedSwatch
            ?: palette.lightMutedSwatch
            ?: palette.dominantSwatch

    private fun buildScheme(
        hue: Float,
        saturation: Float,
        fallback: ColorScheme,
        tones: SchemeTones,
    ): CoverColors {
        val scheme =
            fallback
                .withSurfaceRoles(hue = hue, saturation = saturation, tones = tones)
                .withAccentRoles(hue = hue, saturation = saturation, tones = tones)

        return CoverColors(scheme = scheme, scrim = scrim(dark = tones.isDark), isDark = tones.isDark)
    }

    private fun ColorScheme.withAccentRoles(
        hue: Float,
        saturation: Float,
        tones: SchemeTones,
    ): ColorScheme {
        val calm = saturation * SECONDARY_SATURATION_FACTOR
        val tertiaryHue = shifted(hue = hue, offset = TERTIARY_HUE_OFFSET)
        val primary = readableAccent(hue = hue, saturation = saturation, tones = tones)
        val primaryContainer =
            Color.hsl(hue = hue, saturation = saturation, lightness = tones.container)
        val secondary = readableAccent(hue = hue, saturation = calm, tones = tones)
        val secondaryContainer =
            Color.hsl(hue = hue, saturation = calm, lightness = tones.container)
        val tertiary = readableAccent(hue = tertiaryHue, saturation = saturation, tones = tones)
        val tertiaryContainer =
            Color.hsl(hue = tertiaryHue, saturation = saturation, lightness = tones.container)

        return copy(
            primary = primary,
            onPrimary = bestOn(background = primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = bestOn(background = primaryContainer),
            secondary = secondary,
            onSecondary = bestOn(background = secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = bestOn(background = secondaryContainer),
            tertiary = tertiary,
            onTertiary = bestOn(background = tertiary),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = bestOn(background = tertiaryContainer),
            surfaceTint = primary,
        )
    }

    // One lightness reads differently in each hue: a yellow or a green has to go darker than a blue to be text.
    private fun ColorScheme.readableAccent(
        hue: Float,
        saturation: Float,
        tones: SchemeTones,
    ): Color {
        val step = if (tones.isDark) ACCENT_LIGHTNESS_STEP else -ACCENT_LIGHTNESS_STEP
        val backgrounds = listOf(surface, surfaceContainerHighest)

        val readable =
            generateSequence(tones.primary) { lightness -> lightness + step }
                .takeWhile { lightness -> lightness in 0f..1f }
                .map { lightness -> Color.hsl(hue = hue, saturation = saturation, lightness = lightness) }
                .firstOrNull { color ->
                    backgrounds.all { background -> contrastRatio(first = color, second = background) >= AA_TEXT }
                }

        return readable ?: onSurface
    }

    private fun ColorScheme.withSurfaceRoles(
        hue: Float,
        saturation: Float,
        tones: SchemeTones,
    ): ColorScheme {
        val roles = surfaceRoles(hue = hue, saturation = saturation, tones = tones)

        return copy(
            background = roles.surface,
            onBackground = roles.onSurface,
            surface = roles.surface,
            onSurface = roles.onSurface,
            surfaceVariant = roles.container,
            onSurfaceVariant = roles.onSurfaceVariant,
            inverseSurface = roles.inverseSurface,
            inverseOnSurface = roles.inverseOnSurface,
            inversePrimary = roles.inversePrimary,
            outline = roles.outline,
            outlineVariant = roles.outlineVariant,
            surfaceBright = roles.bright,
            surfaceDim = roles.dim,
            surfaceContainerLowest = roles.lowest,
            surfaceContainerLow = roles.low,
            surfaceContainer = roles.container,
            surfaceContainerHigh = roles.high,
            surfaceContainerHighest = roles.highest,
            scrim = Color.Black,
        )
    }

    private fun surfaceRoles(
        hue: Float,
        saturation: Float,
        tones: SchemeTones,
    ): SurfaceRoles {
        val muted = saturation * tones.surfaceSaturationFactor
        val surface = Color.hsl(hue = hue, saturation = muted, lightness = tones.surface)
        val lowest = Color.hsl(hue = hue, saturation = muted, lightness = tones.surfaceLowest)
        val low = Color.hsl(hue = hue, saturation = muted, lightness = tones.surfaceLow)
        val container = Color.hsl(hue = hue, saturation = muted, lightness = tones.surfaceContainer)
        val high = Color.hsl(hue = hue, saturation = muted, lightness = tones.surfaceHigh)
        val highest = Color.hsl(hue = hue, saturation = muted, lightness = tones.surfaceHighest)
        val dim = Color.hsl(hue = hue, saturation = muted, lightness = tones.surfaceDim)
        val bright = Color.hsl(hue = hue, saturation = muted, lightness = tones.surfaceBright)
        val surfaces = listOf(surface, lowest, low, container, high, highest, dim, bright)
        val onSurface = bestOn(background = surface)
        val onSurfaceVariant =
            ensureContrast(
                preferred = Color.hsl(hue = hue, saturation = VARIANT_SATURATION, lightness = tones.variant),
                backgrounds = surfaces,
                minimum = AA_TEXT,
                fallback = onSurface,
            )
        val outline =
            ensureContrast(
                preferred = Color.hsl(hue = hue, saturation = OUTLINE_SATURATION, lightness = tones.outline),
                backgrounds = listOf(surface),
                minimum = AA_GRAPHICS,
                fallback = onSurface,
            )
        val outlineVariant = Color.hsl(hue = hue, saturation = OUTLINE_SATURATION, lightness = tones.outlineVariant)
        val inverseSurface = Color.hsl(hue = hue, saturation = VARIANT_SATURATION, lightness = tones.inverseSurface)
        val inverseOnSurface = bestOn(background = inverseSurface)
        val inversePrimary =
            ensureContrast(
                preferred = Color.hsl(hue = hue, saturation = saturation, lightness = tones.inversePrimary),
                backgrounds = listOf(inverseSurface),
                minimum = AA_TEXT,
                fallback = inverseOnSurface,
            )

        return SurfaceRoles(
            surface = surface,
            lowest = lowest,
            low = low,
            container = container,
            high = high,
            highest = highest,
            dim = dim,
            bright = bright,
            onSurface = onSurface,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline,
            outlineVariant = outlineVariant,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            inversePrimary = inversePrimary,
        )
    }

    private fun ensureContrast(
        preferred: Color,
        backgrounds: List<Color>,
        minimum: Float,
        fallback: Color,
    ): Color =
        if (backgrounds.all { contrastRatio(first = preferred, second = it) >= minimum }) {
            preferred
        } else {
            fallback
        }

    private fun bestOn(background: Color): Color {
        val blackContrast = contrastRatio(first = Color.Black, second = background)
        val whiteContrast = contrastRatio(first = Color.White, second = background)

        return if (blackContrast >= whiteContrast) Color.Black else Color.White
    }

    private fun contrastRatio(
        first: Color,
        second: Color,
    ): Float {
        val firstLuminance = relativeLuminance(color = first)
        val secondLuminance = relativeLuminance(color = second)
        val lighter = maxOf(a = firstLuminance, b = secondLuminance)
        val darker = minOf(a = firstLuminance, b = secondLuminance)

        return (lighter + BASE_LUMINANCE) / (darker + BASE_LUMINANCE)
    }

    private fun relativeLuminance(color: Color): Float =
        LUMINANCE_RED * linear(channel = color.red) +
            LUMINANCE_GREEN * linear(channel = color.green) +
            LUMINANCE_BLUE * linear(channel = color.blue)

    private fun linear(channel: Float): Float =
        if (channel <= LINEAR_THRESHOLD) {
            channel / LINEAR_DIVISOR
        } else {
            ((channel + GAMMA_OFFSET) / GAMMA_DIVISOR).pow(exponent = GAMMA)
        }

    private fun Float.pow(exponent: Float): Float = toDouble().pow(exponent.toDouble()).toFloat()

    private fun shifted(
        hue: Float,
        offset: Float,
    ): Float = (hue + offset) % FULL_CIRCLE

    private fun hslOf(color: Color): Hsl {
        val red = color.red
        val green = color.green
        val blue = color.blue
        val maximum = maxOf(a = red, b = green, c = blue)
        val minimum = minOf(a = red, b = green, c = blue)
        val delta = maximum - minimum
        val lightness = (maximum + minimum) / TWO

        if (delta == 0f) return Hsl(hue = 0f, saturation = 0f, lightness = lightness)

        val saturation =
            if (lightness > HALF) {
                delta / (TWO - maximum - minimum)
            } else {
                delta / (maximum + minimum)
            }

        val rawHue =
            when (maximum) {
                red -> {
                    (green - blue) / delta + if (green < blue) SIX else 0f
                }

                green -> {
                    (blue - red) / delta + TWO
                }

                else -> {
                    (red - green) / delta + FOUR
                }
            }

        val hue = (rawHue * SIXTY + FULL_CIRCLE) % FULL_CIRCLE

        return Hsl(
            hue = hue,
            saturation = saturation.coerceIn(minimumValue = 0f, maximumValue = 1f),
            lightness = lightness.coerceIn(minimumValue = 0f, maximumValue = 1f),
        )
    }

    private data class SurfaceRoles(
        val surface: Color,
        val lowest: Color,
        val low: Color,
        val container: Color,
        val high: Color,
        val highest: Color,
        val dim: Color,
        val bright: Color,
        val onSurface: Color,
        val onSurfaceVariant: Color,
        val outline: Color,
        val outlineVariant: Color,
        val inverseSurface: Color,
        val inverseOnSurface: Color,
        val inversePrimary: Color,
    )

    private data class Hsl(
        val hue: Float,
        val saturation: Float,
        val lightness: Float,
    )
}
