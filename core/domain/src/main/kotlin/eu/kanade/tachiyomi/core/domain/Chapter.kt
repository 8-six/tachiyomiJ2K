package eu.kanade.tachiyomi.core.domain

data class Chapter(
    val path: String,
    val title: String,
    val sourceOrder: Long,
    val position: ReadingPosition,
    val isRead: Boolean,
    val isBookmarked: Boolean,
)
