package eu.kanade.tachiyomi.core.download

/**
 * A chapter as the queue stores it. [sourceOrder] is the source's order, [dateUpload] is the chapter's upload
 * timestamp, and [chapterNumber] is null when the source does not give a recognized number.
 */
data class DownloadChapter(
    val path: String,
    val title: String,
    val scanlator: String? = null,
    val sourceOrder: Long = 0L,
    val dateUpload: Long = 0L,
    val chapterNumber: Double? = null,
)
