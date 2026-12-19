package eu.kanade.tachiyomi.core.download

/** The bytes one work folder (`Source/Work`) uses under the download root. */
data class DownloadFolderUsage(
    val path: DownloadPath,
    val sourceName: String,
    val workName: String,
    val bytes: Long,
)
