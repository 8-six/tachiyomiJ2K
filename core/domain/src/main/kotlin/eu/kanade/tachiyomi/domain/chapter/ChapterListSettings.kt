package eu.kanade.tachiyomi.domain.chapter

/** How a work's chapter list is sorted and filtered. The defaults are J2K's global defaults. */
data class ChapterListSettings(
    val sort: ChapterSortOrder = ChapterSortOrder.SOURCE,
    val isDescending: Boolean = true,
    val unread: ChapterTriState = ChapterTriState.ANY,
    val downloaded: ChapterTriState = ChapterTriState.ANY,
    val bookmarked: ChapterTriState = ChapterTriState.ANY,
    /** J2K's "Hide chapter titles": rows show the chapter number in place of the title. */
    val isTitleHidden: Boolean = false,
) {
    val hasFilter: Boolean
        get() =
            unread != ChapterTriState.ANY ||
                downloaded != ChapterTriState.ANY ||
                bookmarked != ChapterTriState.ANY
}
