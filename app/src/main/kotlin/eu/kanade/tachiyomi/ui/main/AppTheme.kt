package eu.kanade.tachiyomi.ui.main

import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme

private const val FULL_PERCENT = 100f

/** [TachiTheme] with every Appearance choice of [theme]. */
@Composable
internal fun AppTheme(
    theme: MainThemeState,
    isSystemDark: Boolean,
    content: @Composable () -> Unit,
) {
    TachiTheme(
        darkTheme = isSystemDark,
        theme = theme.activeTheme(systemDark = isSystemDark),
        nightMode = theme.nightMode,
        amoled = theme.isAmoled,
        contrast = theme.contrast,
        corners = theme.corners,
        font = theme.font,
        density = theme.density,
        reduceMotion = theme.isReduceMotion,
        animationSpeed = theme.animationSpeed / FULL_PERCENT,
        paletteStyle = theme.paletteStyle,
        colorSpec = theme.colorSpec,
        content = content,
    )
}
