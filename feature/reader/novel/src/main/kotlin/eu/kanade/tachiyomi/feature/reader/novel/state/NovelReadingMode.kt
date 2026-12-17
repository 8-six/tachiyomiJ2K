package eu.kanade.tachiyomi.feature.reader.novel.state

/** J2K's novel reading modes, stored by value in `novel_reading_mode` and `novel_reading_mode_<seriesKey>`. */
enum class NovelReadingMode(
    val preferenceValue: Int,
) {
    CONTINUOUS(0),
    CHAPTER(1),
    PAGED(2),
    ;

    companion object {
        /** The series value that defers to the default mode. */
        const val SERIES_DEFAULT = -1

        fun fromPreference(value: Int): NovelReadingMode? =
            entries.firstOrNull { mode -> mode.preferenceValue == value }
    }
}
