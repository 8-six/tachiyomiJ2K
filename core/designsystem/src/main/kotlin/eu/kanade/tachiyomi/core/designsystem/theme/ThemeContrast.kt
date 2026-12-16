package eu.kanade.tachiyomi.core.designsystem.theme

enum class ThemeContrast {
    STANDARD,
    MEDIUM,
    HIGH,
    ;

    companion object {
        fun fromLevel(level: Int): ThemeContrast = entries.getOrElse(level) { STANDARD }
    }
}
