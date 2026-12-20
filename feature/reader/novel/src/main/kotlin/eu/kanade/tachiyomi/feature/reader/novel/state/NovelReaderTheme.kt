package eu.kanade.tachiyomi.feature.reader.novel.state

/** The reading themes with J2K's stored `novel_theme` values; [APP] follows the app theme. */
enum class NovelReaderTheme(
    val preferenceValue: Int,
) {
    APP(preferenceValue = 0),
    LIGHT(preferenceValue = 1),
    SEPIA(preferenceValue = 2),
    DARK(preferenceValue = 3),
    BLACK(preferenceValue = 4),
    CUSTOM(preferenceValue = 5),

    /** White paper, black text and no page motion, for e-ink screens. */
    E_INK(preferenceValue = 6),
    ;

    companion object {
        /** An unknown value reads as [APP], J2K's default. */
        fun fromPreference(value: Int): NovelReaderTheme = entries.firstOrNull { it.preferenceValue == value } ?: APP
    }
}
