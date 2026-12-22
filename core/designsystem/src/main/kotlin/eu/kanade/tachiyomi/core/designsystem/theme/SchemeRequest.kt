package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/** What a generated color scheme is made from. */
internal data class SchemeRequest(
    val seed: Color,
    val style: ThemePaletteStyle,
    val spec: ThemeColorSpec,
    val isDark: Boolean,
    val contrast: ThemeContrast,
)
