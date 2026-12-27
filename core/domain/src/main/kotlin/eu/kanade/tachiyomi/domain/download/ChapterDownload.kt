package eu.kanade.tachiyomi.domain.download

/** Where a chapter stands in the download queue; [progress] runs from 0 to 1 while it downloads. */
data class ChapterDownload(
    val status: ChapterDownloadStatus,
    val progress: Float = 0f,
) {
    /** What a tap does at once, as J2K's `downloadOrRemoveMenu`; null means the tap opens [menuActions]. */
    val tapAction: ChapterDownloadAction?
        get() =
            when (status) {
                ChapterDownloadStatus.NOT_DOWNLOADED -> ChapterDownloadAction.DOWNLOAD

                ChapterDownloadStatus.ERROR -> ChapterDownloadAction.RETRY

                ChapterDownloadStatus.QUEUED,
                ChapterDownloadStatus.DOWNLOADING,
                ChapterDownloadStatus.DOWNLOADED,
                -> null
            }

    val menuActions: List<ChapterDownloadAction>
        get() =
            when (status) {
                ChapterDownloadStatus.QUEUED -> listOf(ChapterDownloadAction.START_NOW, ChapterDownloadAction.CANCEL)
                ChapterDownloadStatus.DOWNLOADING -> listOf(ChapterDownloadAction.CANCEL)
                ChapterDownloadStatus.DOWNLOADED -> listOf(ChapterDownloadAction.DELETE)
                ChapterDownloadStatus.NOT_DOWNLOADED, ChapterDownloadStatus.ERROR -> emptyList()
            }
}
