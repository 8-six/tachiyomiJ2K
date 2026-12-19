package eu.kanade.tachiyomi.feature.reader.manga.state

/** J2K's `pref_reader_color_preset` values. */
enum class ColorPreset(
    val prefValue: Int,
) {
    NONE(prefValue = 0),
    SEPIA(prefValue = 1),
    WARM(prefValue = 2),
    COOL(prefValue = 3),

    /** Dark backgrounds with the page's own hues: brightness inverted, then the hue turned back. */
    DARK_PAGES(prefValue = 4),
    ;

    companion object {
        fun fromPreference(value: Int): ColorPreset =
            entries.firstOrNull { preset -> preset.prefValue == value } ?: NONE
    }
}
