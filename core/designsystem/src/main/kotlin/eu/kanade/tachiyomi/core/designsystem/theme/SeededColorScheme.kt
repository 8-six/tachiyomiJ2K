package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.DynamicColor
import com.materialkolor.dynamiccolor.MaterialDynamicColors
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.DynamicScheme
import com.materialkolor.scheme.SchemeContent
import com.materialkolor.scheme.SchemeExpressive
import com.materialkolor.scheme.SchemeFidelity
import com.materialkolor.scheme.SchemeFruitSalad
import com.materialkolor.scheme.SchemeMonochrome
import com.materialkolor.scheme.SchemeNeutral
import com.materialkolor.scheme.SchemeRainbow
import com.materialkolor.scheme.SchemeTonalSpot
import com.materialkolor.scheme.SchemeVibrant

/** A whole Material color scheme grown from [SchemeRequest.seed]. */
internal fun seededColorScheme(request: SchemeRequest): ColorScheme {
    val scheme = dynamicScheme(request)
    val colors = MaterialDynamicColors()

    return lightColorScheme().copy(
        primary = colors.primary().color(scheme),
        onPrimary = colors.onPrimary().color(scheme),
        primaryContainer = colors.primaryContainer().color(scheme),
        onPrimaryContainer = colors.onPrimaryContainer().color(scheme),
        inversePrimary = colors.inversePrimary().color(scheme),
        secondary = colors.secondary().color(scheme),
        onSecondary = colors.onSecondary().color(scheme),
        secondaryContainer = colors.secondaryContainer().color(scheme),
        onSecondaryContainer = colors.onSecondaryContainer().color(scheme),
        tertiary = colors.tertiary().color(scheme),
        onTertiary = colors.onTertiary().color(scheme),
        tertiaryContainer = colors.tertiaryContainer().color(scheme),
        onTertiaryContainer = colors.onTertiaryContainer().color(scheme),
        background = colors.background().color(scheme),
        onBackground = colors.onBackground().color(scheme),
        surface = colors.surface().color(scheme),
        onSurface = colors.onSurface().color(scheme),
        surfaceVariant = colors.surfaceVariant().color(scheme),
        onSurfaceVariant = colors.onSurfaceVariant().color(scheme),
        surfaceTint = colors.surfaceTint().color(scheme),
        inverseSurface = colors.inverseSurface().color(scheme),
        inverseOnSurface = colors.inverseOnSurface().color(scheme),
        error = colors.error().color(scheme),
        onError = colors.onError().color(scheme),
        errorContainer = colors.errorContainer().color(scheme),
        onErrorContainer = colors.onErrorContainer().color(scheme),
        outline = colors.outline().color(scheme),
        outlineVariant = colors.outlineVariant().color(scheme),
        scrim = colors.scrim().color(scheme),
        surfaceBright = colors.surfaceBright().color(scheme),
        surfaceDim = colors.surfaceDim().color(scheme),
        surfaceContainer = colors.surfaceContainer().color(scheme),
        surfaceContainerHigh = colors.surfaceContainerHigh().color(scheme),
        surfaceContainerHighest = colors.surfaceContainerHighest().color(scheme),
        surfaceContainerLow = colors.surfaceContainerLow().color(scheme),
        surfaceContainerLowest = colors.surfaceContainerLowest().color(scheme),
    )
}

private fun DynamicColor.color(scheme: DynamicScheme): Color = Color(getArgb(scheme))

private fun dynamicScheme(request: SchemeRequest): DynamicScheme {
    val create: (Hct, Boolean, Double, ColorSpec.SpecVersion) -> DynamicScheme =
        when (request.style) {
            ThemePaletteStyle.ORIGINAL, ThemePaletteStyle.TONAL_SPOT -> ::SchemeTonalSpot
            ThemePaletteStyle.NEUTRAL -> ::SchemeNeutral
            ThemePaletteStyle.VIBRANT -> ::SchemeVibrant
            ThemePaletteStyle.EXPRESSIVE -> ::SchemeExpressive
            ThemePaletteStyle.RAINBOW -> ::SchemeRainbow
            ThemePaletteStyle.FRUIT_SALAD -> ::SchemeFruitSalad
            ThemePaletteStyle.MONOCHROME -> ::SchemeMonochrome
            ThemePaletteStyle.FIDELITY -> ::SchemeFidelity
            ThemePaletteStyle.CONTENT -> ::SchemeContent
        }

    // The library counts contrast from 0 to 1, and both enums follow the order of the app's levels.
    return create(
        Hct.fromInt(request.seed.toArgb()),
        request.isDark,
        request.contrast.ordinal * CONTRAST_STEP,
        ColorSpec.SpecVersion.entries[request.spec.ordinal],
    )
}

private const val CONTRAST_STEP = 0.5
