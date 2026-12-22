package eu.kanade.tachiyomi.feature.reader.manga.state

/** `page_layout`: J2K's single page, double pages, or double pages only while the screen is landscape. */
enum class PageLayout(
    val prefValue: Int,
) {
    SINGLE_PAGE(prefValue = 0),
    DOUBLE_PAGES(prefValue = 1),
    AUTOMATIC(prefValue = 2),
    SPLIT_PAGES(prefValue = 3),
    ;

    fun isDouble(isLandscape: Boolean): Boolean =
        when (this) {
            SINGLE_PAGE, SPLIT_PAGES -> false
            DOUBLE_PAGES -> true
            AUTOMATIC -> isLandscape
        }

    companion object {
        fun fromPreference(value: Int): PageLayout =
            entries.firstOrNull { layout -> layout.prefValue == value } ?: AUTOMATIC
    }
}
