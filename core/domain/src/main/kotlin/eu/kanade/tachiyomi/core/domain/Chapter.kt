package eu.kanade.tachiyomi.core.domain

data class Chapter(
    val path: String,
    val title: String,
    val sourceOrder: Long,
    val position: ReadingPosition,
    val isRead: Boolean,
    val isBookmarked: Boolean,
    val scanlator: String? = null,
    val chapterNumber: Double? = null,
    val isBlacklisted: Boolean = false,
    val bookmarkColor: Int = 0,
    val dateUpload: Long = 0,
)
