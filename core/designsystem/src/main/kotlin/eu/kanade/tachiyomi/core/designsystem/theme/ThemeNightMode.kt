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

    companion object {
        // J2K stores AppCompatDelegate.MODE_NIGHT_* integers in night_mode.
        private const val NIGHT_FOLLOW_SYSTEM = -1
        private const val NIGHT_NO = 1
        private const val NIGHT_YES = 2

        fun fromStored(value: Int): ThemeNightMode =
            when (value) {
                NIGHT_NO -> LIGHT
                NIGHT_YES -> DARK
                else -> FOLLOW_SYSTEM
            }

        fun toStored(mode: ThemeNightMode): Int =
            when (mode) {
                FOLLOW_SYSTEM -> NIGHT_FOLLOW_SYSTEM
                LIGHT -> NIGHT_NO
                DARK -> NIGHT_YES
            }
    }
}
