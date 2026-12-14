package eu.kanade.tachiyomi.core.data

internal data class ChapterSeed(
    val path: String,
    val title: String = path,
    val sourceOrder: Long = 0L,
    val position: Long = 0L,
    val isRead: Boolean = false,
    val isBookmarked: Boolean = false,
)
