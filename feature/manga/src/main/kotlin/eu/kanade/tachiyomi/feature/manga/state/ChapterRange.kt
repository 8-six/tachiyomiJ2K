package eu.kanade.tachiyomi.feature.manga.state

/** A contiguous range of whole chapter numbers, such as the 2-3 that J2K marks between chapters 1 and 4. */
data class ChapterRange(
    val start: Int,
    val end: Int,
) {
    val count: Int
        get() = end - start + 1
}

/** J2K's `missing_chapters_range` argument: one number for a single chapter, `first-last` for a range. */
internal fun ChapterRange.label(): String = if (start >= end) start.toString() else "$start-$end"
