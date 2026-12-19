package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
data class TachiAppearance(
    val theme: Themes = Themes.MONET,
    val isDark: Boolean = false,
    val isAmoled: Boolean = false,
    val contrast: ThemeContrast = ThemeContrast.STANDARD,
    val corners: ThemeCorners = ThemeCorners.ROUNDED,
    val font: ThemeFont = ThemeFont.SYSTEM,
    val density: ThemeDensity = ThemeDensity.COMFORTABLE,
    val isReduceMotionEnabled: Boolean = false,
    val nightMode: ThemeNightMode = ThemeNightMode.FOLLOW_SYSTEM,
)

val LocalTachiAppearance = staticCompositionLocalOf { TachiAppearance() }
