package eu.kanade.tachiyomi.core.designsystem.theme

enum class ThemeNightMode {
    FOLLOW_SYSTEM,
    LIGHT,
    DARK,
    ;

    fun isDark(systemDark: Boolean): Boolean =
        when (this) {
            FOLLOW_SYSTEM -> systemDark
            LIGHT -> false
            DARK -> true
        }
}
