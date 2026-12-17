package eu.kanade.tachiyomi.feature.downloads.state

/**
 * A chapter of the download queue as the screen shows it. [sourceOrder] is the source's chapter order, where 0 is the
 * newest chapter, as J2K stores it.
 */
data class DownloadItem(
    val key: DownloadItemKey,
    val workTitle: String,
    val sourceName: String,
    val chapterTitle: String,
    val status: DownloadItemStatus,
    val sourceOrder: Long = 0L,
    val downloadedPages: Int = 0,
    val totalPages: Int = 0,
    val error: String? = null,
) {
    val progress: Float
        get() = if (totalPages == 0) 0f else downloadedPages.toFloat() / totalPages
}
