package eu.kanade.tachiyomi.feature.reader.manga.state

/** The bottom bar shortcuts of `reader_bottom_buttons`, in J2K's order. */
enum class ReaderBottomButton(
    val prefValue: String,
) {
    VIEW_CHAPTERS(prefValue = "vc"),
    WEBVIEW(prefValue = "wb"),
    READING_MODE(prefValue = "rm"),
    ROTATION(prefValue = "rot"),
    CROP_BORDERS_PAGED(prefValue = "cbp"),
    CROP_BORDERS_WEBTOON(prefValue = "cbw"),
    PAGE_LAYOUT(prefValue = "pl"),
    SHIFT_DOUBLE_PAGE(prefValue = "sdp"),
    ;

    /** J2K shows the paged buttons only in a paged mode and the long strip crop button only in a strip. */
    fun isShownIn(mode: ReadingMode): Boolean =
        when (this) {
            CROP_BORDERS_PAGED, PAGE_LAYOUT, SHIFT_DOUBLE_PAGE -> mode.isPaged
            CROP_BORDERS_WEBTOON -> !mode.isPaged
            VIEW_CHAPTERS, WEBVIEW, READING_MODE, ROTATION -> true
        }

    companion object {
        fun fromPreference(values: Set<String>): List<ReaderBottomButton> =
            entries.filter { button -> button.prefValue in values }
    }
}
