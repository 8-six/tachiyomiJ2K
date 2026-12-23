package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.Chapter

/** What the library counts in one work's chapters; the hidden ones are already left out. */
data class ChapterTally(
    val total: Int = 0,
    val read: Int = 0,
    val bookmarked: Int = 0,
    /** The colors of the bookmarked chapters, for the search by bookmark color. */
    val bookmarkColors: Set<Int> = emptySet(),
) {
    val unread: Int get() = total - read

    companion object {
        /** The counts of [chapters], leaving out the hidden ones. */
        fun from(chapters: List<Chapter>): ChapterTally {
            val visible = chapters.filterNot { chapter -> chapter.isBlacklisted }

            return ChapterTally(
                total = visible.size,
                read = visible.count { chapter -> chapter.isRead },
                bookmarked = visible.count { chapter -> chapter.isBookmarked },
                bookmarkColors =
                    visible
                        .filter { chapter -> chapter.isBookmarked }
                        .mapTo(mutableSetOf()) { chapter -> chapter.bookmarkColor },
            )
        }
    }
}
