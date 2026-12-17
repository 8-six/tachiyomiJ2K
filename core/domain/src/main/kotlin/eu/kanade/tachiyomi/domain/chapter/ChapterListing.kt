package eu.kanade.tachiyomi.domain.chapter

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.domain.library.LibrarySmartMerge

/** J2K's `ChapterFilter` and `ChapterSort` for the details screen. */
object ChapterListing {
    // J2K's chapter_number is -1 when the source gives none.
    private const val NO_NUMBER = -1.0

    /**
     * The chapters the list shows, in its order: hidden (blacklisted) chapters and hidden groups go first, smart merge
     * keeps one chapter per number, then the three filters apply and [settings] sorts what is left.
     */
    fun visible(
        chapters: List<Chapter>,
        settings: ChapterListSettings,
        scanlators: ScanlatorSettings,
        isSmartMergeGlobal: Boolean,
        isDownloaded: (Chapter) -> Boolean,
    ): List<Chapter> {
        val sourceOrdered = chapters.sortedWith(compareBy<Chapter> { it.sourceOrder }.thenBy { it.path })
        val merged =
            LibrarySmartMerge.chapters(
                chapters = sourceOrdered,
                filteredScanlators = scanlators.storedHidden,
                scanlatorPriority = scanlators.storedPriority,
                isSmartMergeEnabled = LibrarySmartMerge.isEnabled(scanlators.mergeMode, isSmartMergeGlobal),
            )

        val filtered =
            merged.filter { chapter ->
                settings.unread.keeps(!chapter.isRead) &&
                    settings.bookmarked.keeps(chapter.isBookmarked) &&
                    (settings.downloaded == ChapterTriState.ANY || settings.downloaded.keeps(isDownloaded(chapter)))
            }

        return filtered.sortedWith(comparator(sort = settings.sort, isDescending = settings.isDescending))
    }

    fun comparator(
        sort: ChapterSortOrder,
        isDescending: Boolean,
    ): Comparator<Chapter> {
        val ascending =
            when (sort) {
                // Sources list the newest chapter first, so reading order runs from the highest source order down.
                ChapterSortOrder.SOURCE -> compareByDescending<Chapter> { chapter -> chapter.sourceOrder }

                ChapterSortOrder.NUMBER -> compareBy { chapter -> chapter.chapterNumber ?: NO_NUMBER }

                ChapterSortOrder.UPLOAD_DATE -> compareBy { chapter -> chapter.dateUpload }
            }

        return if (isDescending) ascending.reversed() else ascending
    }

    /** J2K's `getNextUnreadChapter`: the first unread chapter of [visible] in reading order under [sort]. */
    fun nextUnread(
        visible: List<Chapter>,
        sort: ChapterSortOrder,
    ): Chapter? = visible.sortedWith(comparator(sort = sort, isDescending = false)).firstOrNull { !it.isRead }

    /**
     * J2K's "Mark previous as read": the chapters before [path] in reading order, which is the list reversed when it
     * is sorted descending.
     */
    fun previous(
        listed: List<Chapter>,
        path: String,
        isDescending: Boolean,
    ): List<Chapter> {
        val readingOrder = if (isDescending) listed.asReversed() else listed
        val index = readingOrder.indexOfFirst { chapter -> chapter.path == path }

        return if (index < 0) emptyList() else readingOrder.take(index)
    }

    private fun ChapterTriState.keeps(isIncluded: Boolean): Boolean =
        when (this) {
            ChapterTriState.ANY -> true
            ChapterTriState.INCLUDE -> isIncluded
            ChapterTriState.EXCLUDE -> !isIncluded
        }
}
