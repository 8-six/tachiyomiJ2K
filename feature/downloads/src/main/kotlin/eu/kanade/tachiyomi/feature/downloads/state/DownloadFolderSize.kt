package eu.kanade.tachiyomi.feature.downloads.state

/** One work folder of the downloads folder and the bytes it uses. [id] names it to [DownloadsStorage.delete]. */
data class DownloadFolderSize(
    val id: String,
    val sourceName: String,
    val workName: String,
    val bytes: Long,
)
