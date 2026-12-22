package eu.kanade.tachiyomi.core.designsystem.theme

/** The Appearance choices that turn a theme's colors into the ones drawn. */
internal data class PaletteOptions(
    val style: ThemePaletteStyle,
    val spec: ThemeColorSpec,
    val isDark: Boolean,
    val isAmoled: Boolean,
    val contrast: ThemeContrast,
)
