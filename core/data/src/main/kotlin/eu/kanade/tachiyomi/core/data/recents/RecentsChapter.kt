package eu.kanade.tachiyomi.core.data.recents

/** A chapter as the Recents screens show it. */
data class RecentsChapter(
    val path: String,
    val title: String,
    val number: Double?,
    val sourceOrder: Long,
    val isRead: Boolean,
    val isBookmarked: Boolean,
    val scanlator: String?,
    val dateFetch: Long,
    val dateUpload: Long,
    val pagesLeft: Long,
)
