package eu.kanade.tachiyomi.core.download

data class DownloadTask(
    val target: DownloadTarget,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val error: String? = null,
    val progress: DownloadProgress = DownloadProgress(),
) {
    val key: DownloadKey
        get() = target.key
}
