package eu.kanade.tachiyomi.data.shortcut

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.domain.chapter.ChapterListing
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.chapter.ScanlatorSettings
import eu.kanade.tachiyomi.domain.library.LibrarySmartMerge

/**
 * The chapter a series shortcut opens while "Series shortcuts open new chapters" is on, as J2K's
 * `getNextUnreadChapter(chapters, andFiltered = false)`: hidden scanlators, blacklisted chapters and smart merge
 * apply, the read, download and bookmark filters of the list do not, and [sort] runs in reading order. Null when
 * every chapter is read, which opens the details as J2K does.
 */
fun shortcutChapter(
    chapters: List<Chapter>,
    sort: ChapterSortOrder,
    scanlators: ScanlatorSettings,
    isSmartMergeGlobal: Boolean,
): Chapter? {
    val sourceOrdered = chapters.sortedWith(compareBy<Chapter> { chapter -> chapter.sourceOrder }.thenBy { it.path })
    val shown =
        LibrarySmartMerge.chapters(
            chapters = sourceOrdered,
            filteredScanlators = scanlators.storedHidden,
            scanlatorPriority = scanlators.storedPriority,
            isSmartMergeEnabled = LibrarySmartMerge.isEnabled(scanlators.mergeMode, isSmartMergeGlobal),
        )

    return ChapterListing.nextUnread(visible = shown, sort = sort)
}
