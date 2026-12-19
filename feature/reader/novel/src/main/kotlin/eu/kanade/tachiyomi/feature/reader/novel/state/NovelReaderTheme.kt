package eu.kanade.tachiyomi.feature.reader.novel.state

/** The reading themes, stored in `novel_theme` by position, so the order is the stored format. */
enum class NovelReaderTheme {
    LIGHT,
    SEPIA,
    DARK,
    BLACK,
    CUSTOM,
    ;

    val preferenceValue: Int
        get() = ordinal

    companion object {
        /** An unknown value reads as [LIGHT]. */
        fun fromPreference(value: Int): NovelReaderTheme = entries.getOrNull(value) ?: LIGHT
    }
}
