package eu.kanade.tachiyomi.feature.reader.manga.state

/**
 * The bottom bar shortcuts of `reader_bottom_buttons` this reader has, in J2K's order. J2K's chapter list and shift
 * double pages buttons ("vc", "sdp") have no counterpart here yet; their stored values are kept and ignored.
 */
enum class ReaderBottomButton(
    val prefValue: String,
) {
    WEBVIEW(prefValue = "wb"),
    READING_MODE(prefValue = "rm"),
    ROTATION(prefValue = "rot"),
    CROP_BORDERS_PAGED(prefValue = "cbp"),
    CROP_BORDERS_WEBTOON(prefValue = "cbw"),
    PAGE_LAYOUT(prefValue = "pl"),
    ;

    /** J2K shows the paged buttons only in a paged mode and the long strip crop button only in a strip. */
    fun isShownIn(mode: ReadingMode): Boolean =
        when (this) {
            CROP_BORDERS_PAGED, PAGE_LAYOUT -> mode.isPaged
            CROP_BORDERS_WEBTOON -> !mode.isPaged
            WEBVIEW, READING_MODE, ROTATION -> true
        }

    companion object {
        fun fromPreference(values: Set<String>): List<ReaderBottomButton> =
            entries.filter { button -> button.prefValue in values }
    }
}
