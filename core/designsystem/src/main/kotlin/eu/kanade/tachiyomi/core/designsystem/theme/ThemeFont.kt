package eu.kanade.tachiyomi.core.designsystem.theme

enum class ThemeFont {
    SYSTEM,
    ROUNDED,
    SERIF,
    ;

    companion object {
        fun fromLevel(level: Int): ThemeFont = entries.getOrElse(level) { SYSTEM }
    }
}
