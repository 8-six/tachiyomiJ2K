package eu.kanade.tachiyomi.core.data

data class ChapterRecord(
    val path: String,
    val title: String,
    val sourceOrder: Long = 0,
    val position: Long = 0,
    val isRead: Boolean = false,
    val isBookmarked: Boolean = false,
    val scanlator: String? = null,
    val bookmarkColor: Int = 0,
    val isBlacklisted: Boolean = false,
    val dateFetch: Long = 0,
    val dateUpload: Long = 0,
    val pagesLeft: Long = 0,
    val chapterNumber: Double? = null,
    val memo: String = "{}",
)
