package eu.kanade.tachiyomi.feature.reader.manga.state

/** `pref_reader_theme_key`. */
enum class ReaderBackground {
    WHITE,
    BLACK,
    GRAY,
    THEME,

    /** J2K's colour per page, read from its edges, over white. */
    SMART_PAGE,

    /** As [SMART_PAGE], over the theme's background instead of white. */
    SMART_THEME,
    ;

    /** The ARGB colour J2K fills behind two joined pages: its reader gray, black, or white for every other choice. */
    val prefValue: Int
        get() =
            when (this) {
                WHITE -> 0
                BLACK -> 1
                SMART_PAGE -> PREF_SMART_PAGE
                SMART_THEME -> PREF_SMART_THEME
                GRAY -> PREF_GRAY
                THEME -> PREF_THEME
            }

    val joinColor: Int
        get() =
            when (this) {
                BLACK -> BLACK_ARGB
                GRAY -> GRAY_ARGB
                WHITE, THEME, SMART_PAGE, SMART_THEME -> WHITE_ARGB
            }

    companion object {
        private const val BLACK_ARGB = 0xFF000000.toInt()
        private const val GRAY_ARGB = 0xFF202125.toInt()
        private const val WHITE_ARGB = 0xFFFFFFFF.toInt()
        private const val PREF_SMART_PAGE = 2
        private const val PREF_SMART_THEME = 3
        private const val PREF_GRAY = 4

        // Any other number follows the theme.
        private const val PREF_THEME = 5

        fun fromPreference(value: Int): ReaderBackground =
            when (value) {
                0 -> WHITE
                1 -> BLACK
                PREF_SMART_PAGE -> SMART_PAGE
                PREF_SMART_THEME -> SMART_THEME
                PREF_GRAY -> GRAY
                else -> THEME
            }
    }
}
