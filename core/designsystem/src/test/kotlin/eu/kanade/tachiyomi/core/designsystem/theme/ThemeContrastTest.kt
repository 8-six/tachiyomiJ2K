package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.pow

class ThemeContrastTest {
    @Test
    fun `every theme passes AA in light standard`() {
        Themes.entries.forEach { theme ->
            assertSchemeContrast("$theme light", LightThemePalettes.paletteFor(theme))
        }
    }

    @Test
    fun `every theme passes AA in dark standard`() {
        Themes.entries.forEach { theme ->
            assertSchemeContrast("$theme dark", DarkThemePalettes.paletteFor(theme))
        }
    }

    @Test
    fun `every theme passes AA in dark AMOLED`() {
        Themes.entries.forEach { theme ->
            val scheme = DarkThemePalettes.paletteFor(theme).withAmoled(amoled = true)

            assertSchemeContrast("$theme AMOLED", scheme)
            assertTrue(scheme.background == Color.Black)
            assertTrue(scheme.surface == Color.Black)
            assertTrue(scheme.surfaceVariant == Color.Black)
            assertTrue(scheme.surfaceContainer == Color.Black)
        }
    }

    @Test
    fun `contrast modes keep AA for every theme in light, dark and AMOLED`() {
        ThemeContrast.entries.forEach { contrast ->
            Themes.entries.forEach { theme ->
                assertSchemeContrast(
                    "$theme light $contrast",
                    LightThemePalettes.paletteFor(theme).withContrast(contrast),
                )
                assertSchemeContrast(
                    "$theme dark $contrast",
                    DarkThemePalettes.paletteFor(theme).withContrast(contrast),
                )
                assertSchemeContrast(
                    "$theme dark AMOLED $contrast",
                    DarkThemePalettes.paletteFor(theme).withAmoled(amoled = true).withContrast(contrast),
                )
            }
        }
    }

    @Test
    fun `fixed roles follow each theme and differ from the M3 baseline`() {
        val baseline = fixedRoles(lightColorScheme()).toMap()

        Themes.entries.forEach { theme ->
            val lightRoles = fixedRoles(LightThemePalettes.paletteFor(theme))
            val darkRoles = fixedRoles(DarkThemePalettes.paletteFor(theme))

            assertEquals(lightRoles, darkRoles, "$theme light and dark fixed roles")
            lightRoles.forEach { (role, color) ->
                val baselineColor = checkNotNull(baseline[role]) { "missing baseline role $role" }

                assertTrue(
                    color != baselineColor,
                    "$theme $role uses the M3 baseline color $baselineColor",
                )
            }
        }
    }

    @Test
    fun `high contrast strengthens variant text and outlines`() {
        val scheme = LightThemePalettes.paletteFor(Themes.DEFAULT).withContrast(ThemeContrast.HIGH)

        assertTrue(scheme.onSurfaceVariant == scheme.onSurface)
        assertTrue(scheme.outline == scheme.onSurface)
        assertTrue(scheme.outlineVariant == scheme.onSurface)
    }

    private fun assertSchemeContrast(
        label: String,
        scheme: ColorScheme,
    ) {
        contrastPairs(scheme).forEach { (role, colors) ->
            val ratio = contrastRatio(first = colors.first, second = colors.second)

            assertTrue(ratio >= AA_TEXT, "$label $role contrast is $ratio, expected at least $AA_TEXT")
        }

        val outlineOnSurface = contrastRatio(first = scheme.outline, second = scheme.surface)

        assertTrue(
            outlineOnSurface >= AA_GRAPHICS,
            "$label outline/surface contrast is $outlineOnSurface, expected at least $AA_GRAPHICS",
        )
    }

    private fun contrastPairs(scheme: ColorScheme): List<Pair<String, Pair<Color, Color>>> =
        accentContrastPairs(scheme) + fixedContrastPairs(scheme) + surfaceContrastPairs(scheme)

    private fun accentContrastPairs(scheme: ColorScheme): List<Pair<String, Pair<Color, Color>>> =
        listOf(
            "primary/onPrimary" to (scheme.primary to scheme.onPrimary),
            "primaryContainer/onPrimaryContainer" to (scheme.primaryContainer to scheme.onPrimaryContainer),
            "secondary/onSecondary" to (scheme.secondary to scheme.onSecondary),
            "secondaryContainer/onSecondaryContainer" to
                (scheme.secondaryContainer to scheme.onSecondaryContainer),
            "tertiary/onTertiary" to (scheme.tertiary to scheme.onTertiary),
            "tertiaryContainer/onTertiaryContainer" to
                (scheme.tertiaryContainer to scheme.onTertiaryContainer),
            "error/onError" to (scheme.error to scheme.onError),
            "errorContainer/onErrorContainer" to (scheme.errorContainer to scheme.onErrorContainer),
            "inverseSurface/inverseOnSurface" to (scheme.inverseSurface to scheme.inverseOnSurface),
            "inverseSurface/inversePrimary" to (scheme.inverseSurface to scheme.inversePrimary),
        )

    private fun fixedContrastPairs(scheme: ColorScheme): List<Pair<String, Pair<Color, Color>>> =
        listOf(
            "primaryFixed/onPrimaryFixed" to (scheme.primaryFixed to scheme.onPrimaryFixed),
            "primaryFixed/onPrimaryFixedVariant" to (scheme.primaryFixed to scheme.onPrimaryFixedVariant),
            "primaryFixedDim/onPrimaryFixed" to (scheme.primaryFixedDim to scheme.onPrimaryFixed),
            "primaryFixedDim/onPrimaryFixedVariant" to
                (scheme.primaryFixedDim to scheme.onPrimaryFixedVariant),
            "secondaryFixed/onSecondaryFixed" to (scheme.secondaryFixed to scheme.onSecondaryFixed),
            "secondaryFixed/onSecondaryFixedVariant" to
                (scheme.secondaryFixed to scheme.onSecondaryFixedVariant),
            "secondaryFixedDim/onSecondaryFixed" to
                (scheme.secondaryFixedDim to scheme.onSecondaryFixed),
            "secondaryFixedDim/onSecondaryFixedVariant" to
                (scheme.secondaryFixedDim to scheme.onSecondaryFixedVariant),
            "tertiaryFixed/onTertiaryFixed" to (scheme.tertiaryFixed to scheme.onTertiaryFixed),
            "tertiaryFixed/onTertiaryFixedVariant" to
                (scheme.tertiaryFixed to scheme.onTertiaryFixedVariant),
            "tertiaryFixedDim/onTertiaryFixed" to
                (scheme.tertiaryFixedDim to scheme.onTertiaryFixed),
            "tertiaryFixedDim/onTertiaryFixedVariant" to
                (scheme.tertiaryFixedDim to scheme.onTertiaryFixedVariant),
        )

    private fun surfaceContrastPairs(scheme: ColorScheme): List<Pair<String, Pair<Color, Color>>> =
        listOf(
            "background/onBackground" to (scheme.background to scheme.onBackground),
            "surface/onSurface" to (scheme.surface to scheme.onSurface),
            "surface/onSurfaceVariant" to (scheme.surface to scheme.onSurfaceVariant),
            "surfaceVariant/onSurfaceVariant" to (scheme.surfaceVariant to scheme.onSurfaceVariant),
            "surfaceContainerLowest/onSurface" to (scheme.surfaceContainerLowest to scheme.onSurface),
            "surfaceContainerLowest/onSurfaceVariant" to
                (scheme.surfaceContainerLowest to scheme.onSurfaceVariant),
            "surfaceContainerLow/onSurface" to (scheme.surfaceContainerLow to scheme.onSurface),
            "surfaceContainerLow/onSurfaceVariant" to (scheme.surfaceContainerLow to scheme.onSurfaceVariant),
            "surfaceContainer/onSurface" to (scheme.surfaceContainer to scheme.onSurface),
            "surfaceContainer/onSurfaceVariant" to (scheme.surfaceContainer to scheme.onSurfaceVariant),
            "surfaceContainerHigh/onSurface" to (scheme.surfaceContainerHigh to scheme.onSurface),
            "surfaceContainerHigh/onSurfaceVariant" to
                (scheme.surfaceContainerHigh to scheme.onSurfaceVariant),
            "surfaceContainerHighest/onSurface" to (scheme.surfaceContainerHighest to scheme.onSurface),
            "surfaceContainerHighest/onSurfaceVariant" to
                (scheme.surfaceContainerHighest to scheme.onSurfaceVariant),
            "surfaceDim/onSurface" to (scheme.surfaceDim to scheme.onSurface),
            "surfaceDim/onSurfaceVariant" to (scheme.surfaceDim to scheme.onSurfaceVariant),
            "surfaceBright/onSurface" to (scheme.surfaceBright to scheme.onSurface),
            "surfaceBright/onSurfaceVariant" to (scheme.surfaceBright to scheme.onSurfaceVariant),
        )

    private fun fixedRoles(scheme: ColorScheme): List<Pair<String, Color>> =
        listOf(
            "primaryFixed" to scheme.primaryFixed,
            "primaryFixedDim" to scheme.primaryFixedDim,
            "onPrimaryFixed" to scheme.onPrimaryFixed,
            "onPrimaryFixedVariant" to scheme.onPrimaryFixedVariant,
            "secondaryFixed" to scheme.secondaryFixed,
            "secondaryFixedDim" to scheme.secondaryFixedDim,
            "onSecondaryFixed" to scheme.onSecondaryFixed,
            "onSecondaryFixedVariant" to scheme.onSecondaryFixedVariant,
            "tertiaryFixed" to scheme.tertiaryFixed,
            "tertiaryFixedDim" to scheme.tertiaryFixedDim,
            "onTertiaryFixed" to scheme.onTertiaryFixed,
            "onTertiaryFixedVariant" to scheme.onTertiaryFixedVariant,
        )

    private fun contrastRatio(
        first: Color,
        second: Color,
    ): Double {
        val firstLuminance = luminance(color = first)
        val secondLuminance = luminance(color = second)
        val lighter = if (firstLuminance >= secondLuminance) firstLuminance else secondLuminance
        val darker = if (firstLuminance >= secondLuminance) secondLuminance else firstLuminance

        return (lighter + BASE) / (darker + BASE)
    }

    private fun luminance(color: Color): Double =
        LUMINANCE_RED * linear(color.red.toDouble()) +
            LUMINANCE_GREEN * linear(color.green.toDouble()) +
            LUMINANCE_BLUE * linear(color.blue.toDouble())

    private fun linear(channel: Double): Double =
        if (channel <= LINEAR_THRESHOLD) {
            channel / LINEAR_DIVISOR
        } else {
            ((channel + GAMMA_OFFSET) / GAMMA_DIVISOR).pow(GAMMA)
        }

    private companion object {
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
