package eu.kanade.tachiyomi.feature.reader.manga.state

/** `pref_reader_theme_key`; J2K's two smart colors read the page edges, which this reader replaces with the theme. */
enum class ReaderBackground {
    WHITE,
    BLACK,
    GRAY,
    THEME,
    ;

    companion object {
        private const val PREF_GRAY = 4

        fun fromPreference(value: Int): ReaderBackground =
            when (value) {
                0 -> WHITE
                1 -> BLACK
                PREF_GRAY -> GRAY
                else -> THEME
            }
    }
}
