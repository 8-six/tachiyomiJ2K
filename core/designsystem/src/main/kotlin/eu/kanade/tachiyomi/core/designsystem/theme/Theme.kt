package eu.kanade.tachiyomi.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.LocalTonalElevationEnabled
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember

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
    density: ThemeDensity = ThemeDensity.COMFORTABLE,
    reduceMotion: Boolean = false,
    animationSpeed: Float = 1f,
    paletteStyle: ThemePaletteStyle = ThemePaletteStyle.ORIGINAL,
    colorSpec: ThemeColorSpec = ThemeColorSpec.SPEC_2021,
    content: @Composable () -> Unit,
) {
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

    val isDynamic = theme == Themes.MONET && dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme =
        tachiColorScheme(
            themed = themeColorScheme(theme = theme, isDark = isDark, isDynamic = isDynamic),
            options =
                PaletteOptions(
                    style = paletteStyle,
                    spec = colorSpec,
                    isDark = isDark,
                    isAmoled = isDark && amoled,
                    contrast = contrast,
                ),
        )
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
        LocalMinimumInteractiveComponentSize provides spacing.control,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            motionScheme = motionSchemeFor(speed = animationSpeed, isReduced = isEffectiveReduceMotion),
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}

// The standard scheme of the compact style: springs that barely overshoot, as J2K's quick motion does.
internal fun motionSchemeFor(
    speed: Float = 1f,
    isReduced: Boolean = false,
): MotionScheme {
    val scheme = MotionScheme.standard()

    return when {
        isReduced -> StillMotionScheme
        speed == 1f -> scheme
        else -> ScaledMotionScheme(base = scheme, speed = speed)
    }
}
