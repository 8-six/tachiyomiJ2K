package eu.kanade.tachiyomi.feature.manga.state

/** Where a chapter stands in the download queue; [progress] runs from 0 to 1 while it downloads. */
data class EntryChapterDownload(
    val status: EntryDownloadStatus,
    val progress: Float = 0f,
) {
    /** The actions J2K's chapter menu offers for this state. */
    val actions: List<EntryDownloadAction>
        get() =
            when (status) {
                EntryDownloadStatus.NOT_DOWNLOADED -> listOf(EntryDownloadAction.DOWNLOAD)
                EntryDownloadStatus.ERROR -> listOf(EntryDownloadAction.RETRY, EntryDownloadAction.CANCEL)
                EntryDownloadStatus.QUEUED -> listOf(EntryDownloadAction.START_NOW, EntryDownloadAction.CANCEL)
                EntryDownloadStatus.DOWNLOADING -> listOf(EntryDownloadAction.CANCEL)
                EntryDownloadStatus.DOWNLOADED -> listOf(EntryDownloadAction.DELETE)
            }
}
