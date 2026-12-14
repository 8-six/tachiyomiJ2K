package eu.kanade.tachiyomi.core.download

data class DownloadWork(
    val source: DownloadSource,
    val path: String,
    val title: String,
) {
    val key: DownloadWorkKey
        get() = DownloadWorkKey(sourceId = source.id, workPath = path)
}
