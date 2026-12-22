package eu.kanade.tachiyomi.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTonalElevationEnabled
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

// TachiTheme exposes every Appearance preference from Settings in one call.
@Suppress("LongParameterList")
@Composable
fun TachiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    theme: Themes = Themes.MONET,
    nightMode: ThemeNightMode = ThemeNightMode.FOLLOW_SYSTEM,
    amoled: Boolean = false,
    contrast: ThemeContrast = ThemeContrast.STANDARD,
    corners: ThemeCorners = ThemeCorners.ROUNDED,
    font: ThemeFont = ThemeFont.SYSTEM,
    density: ThemeDensity = ThemeDensity.SPACIOUS,
    reduceMotion: Boolean = false,
    animationSpeed: Float = 1f,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isDark =
        when (nightMode) {
            ThemeNightMode.FOLLOW_SYSTEM -> {
                darkTheme && theme.isFollowingSystem
            }

            ThemeNightMode.LIGHT -> {
                false
            }

            ThemeNightMode.DARK -> {
                true
            }
        }

    val colorScheme =
        when {
            theme == Themes.MONET && dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            isDark -> {
                DarkThemePalettes.paletteFor(theme)
            }

            else -> {
                LightThemePalettes.paletteFor(theme)
            }
        }.withAmoled(isDark && amoled)
            .withContrast(contrast)
    val isEffectiveReduceMotion = rememberReduceMotion(reduceMotion)
    val appearance =
        TachiAppearance(
            theme = theme,
            isDark = isDark,
            isAmoled = isDark && amoled,
            contrast = contrast,
            corners = corners,
            font = font,
            density = density,
            isReduceMotionEnabled = isEffectiveReduceMotion,
            nightMode = nightMode,
        )
    val spacing = remember(density) { TachiSpacing.forDensity(density) }
    val typography = remember(font) { tachiTypography(font) }
    val shapes = remember(corners) { tachiShapes(corners) }

    CompositionLocalProvider(
        LocalTachiAppearance provides appearance,
        LocalReduceMotion provides isEffectiveReduceMotion,
        LocalTachiSpacing provides spacing,
        LocalTonalElevationEnabled provides false,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            motionScheme = motionSchemeFor(isEffectiveReduceMotion, animationSpeed),
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}

// Expressive spring motion as in Material 3 Expressive; reduced motion keeps the calmer standard scheme.
internal fun motionSchemeFor(
    reduceMotion: Boolean,
    speed: Float = 1f,
): MotionScheme {
    val scheme = if (reduceMotion) MotionScheme.standard() else MotionScheme.expressive()

    return if (speed == 1f) scheme else ScaledMotionScheme(base = scheme, speed = speed)
}
