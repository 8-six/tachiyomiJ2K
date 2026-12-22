package eu.kanade.tachiyomi.ui.main

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeColorSpec
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.ThemePaletteStyle
import eu.kanade.tachiyomi.core.designsystem.theme.Themes

@Immutable
data class MainThemeState(
    val lightTheme: Themes = Themes.MONET,
    val darkTheme: Themes = Themes.MONET,
    val nightMode: ThemeNightMode = ThemeNightMode.FOLLOW_SYSTEM,
    val isAmoled: Boolean = false,
    val contrast: ThemeContrast = ThemeContrast.STANDARD,
    val corners: ThemeCorners = ThemeCorners.ROUNDED,
    val font: ThemeFont = ThemeFont.SYSTEM,
    val density: ThemeDensity = ThemeDensity.COMFORTABLE,
    val isReduceMotion: Boolean = false,
    val animationSpeed: Int = 100,
    val displayScale: Int = 100,
    val isFloatingNavBar: Boolean = false,
    val paletteStyle: ThemePaletteStyle = ThemePaletteStyle.ORIGINAL,
    val colorSpec: ThemeColorSpec = ThemeColorSpec.SPEC_2021,
)

fun MainThemeState.activeTheme(systemDark: Boolean): Themes =
    if (nightMode.isDark(systemDark)) darkTheme else lightTheme
