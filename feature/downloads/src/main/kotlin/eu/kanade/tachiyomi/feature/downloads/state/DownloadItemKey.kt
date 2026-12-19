package eu.kanade.tachiyomi.feature.downloads.state

/** One chapter in the queue: its source, the work path and the chapter path. */
data class DownloadItemKey(
    val sourceId: Long,
    val workPath: String,
    val chapterPath: String,
) {
    val group: DownloadGroupKey
        get() = DownloadGroupKey(sourceId = sourceId, workPath = workPath)
}
