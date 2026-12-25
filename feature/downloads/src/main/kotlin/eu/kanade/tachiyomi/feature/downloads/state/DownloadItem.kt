package eu.kanade.tachiyomi.feature.downloads.state

/**
 * A chapter of the download queue as the screen shows it. [sourceOrder] is the source's chapter order, where 0 is the
 * newest chapter, as J2K stores it. [dateUpload] is the chapter's upload time in milliseconds and [chapterNumber] is
 * null when the source gives no recognized number. [isFolderMissing] says that it failed on the folder of the
 * downloads, which the user can choose again.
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
    val dateUpload: Long = 0L,
    val chapterNumber: Double? = null,
    val isFolderMissing: Boolean = false,
) {
    val progress: Float
        get() = if (totalPages == 0) 0f else downloadedPages.toFloat() / totalPages
}
