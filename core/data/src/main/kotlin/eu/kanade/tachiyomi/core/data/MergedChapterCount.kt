package eu.kanade.tachiyomi.core.data

/** How many chapters a member of a merged work has, and which of them the merged work shows. */
data class MergedChapterCount(
    val stored: Int = 0,
    val used: Int = 0,
    /** The numbers of the used ones, each once; a chapter without a number is only in [used]. */
    val usedNumbers: Set<Double> = emptySet(),
)
