package eu.kanade.tachiyomi.feature.reader.manga.state

/** The bottom bar shortcuts of `reader_bottom_buttons` this reader has; the others are not shown yet. */
enum class ReaderBottomButton(
    val prefValue: String,
) {
    READING_MODE(prefValue = "rm"),
    ROTATION(prefValue = "rot"),
    ;

    companion object {
        fun fromPreference(values: Set<String>): List<ReaderBottomButton> =
            entries.filter { button -> button.prefValue in values }
    }
}
