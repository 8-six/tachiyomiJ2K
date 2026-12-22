package eu.kanade.tachiyomi.core.designsystem.theme

/** How colors are generated from the theme's accent. [ORIGINAL] keeps the colors the theme ships with. */
enum class ThemePaletteStyle {
    ORIGINAL,
    TONAL_SPOT,
    NEUTRAL,
    VIBRANT,
    EXPRESSIVE,
    RAINBOW,
    FRUIT_SALAD,
    MONOCHROME,
    FIDELITY,
    CONTENT,
    ;

    companion object {
        fun fromLevel(level: Int): ThemePaletteStyle = entries.getOrNull(level) ?: ORIGINAL
    }
}
