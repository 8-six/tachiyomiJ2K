package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.Chapter

/**
 * One work's chapters as the library needs them: counts, not the chapters, so a library of thousands of works reads
 * one row per work.
 */
data class LibraryChapters(
    /** Every stored chapter, hidden ones included: what a filtered library's chapter range counts. */
    val listed: Int = 0,
    /** The counts the entry shows; [applySmartMerge] picks [filtered] or [merged]. */
    val shown: ChapterTally = ChapterTally(),
    /** Without the work's excluded scanlators. */
    val filtered: ChapterTally = shown,
    /** Without them and with smart merge's duplicates gone. */
    val merged: ChapterTally = filtered,
) {
    companion object {
        /** The counts of a work whose chapters are at hand, with its scanlator choices. */
        fun from(
            chapters: List<Chapter>,
            filteredScanlators: String? = null,
            scanlatorPriority: String? = null,
        ): LibraryChapters {
            val filtered =
                LibrarySmartMerge.chapters(
                    chapters = chapters,
                    filteredScanlators = filteredScanlators,
                    scanlatorPriority = scanlatorPriority,
                    isSmartMergeEnabled = false,
                )
            val merged =
                LibrarySmartMerge.smartMerged(
                    chapters = filtered,
                    priority = LibrarySmartMerge.priority(workPriority = scanlatorPriority),
                )

            return LibraryChapters(
                listed = chapters.size,
                shown = ChapterTally.from(chapters),
                filtered = ChapterTally.from(filtered),
                merged = ChapterTally.from(merged),
            )
        }
    }
}
