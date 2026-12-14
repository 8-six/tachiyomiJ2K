package eu.kanade.tachiyomi.core.download

data class OfflineResource(
    val name: String,
    val path: DownloadPath,
    val archiveEntry: String? = null,
)
