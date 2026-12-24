package eu.kanade.tachiyomi.core.data

/** How many chapters a member of a merged work has, and how many of them the merged work shows. */
data class MergedChapterCount(
    val stored: Int = 0,
    val used: Int = 0,
)
