package eu.kanade.tachiyomi.core.download

data class OfflinePage(
    val index: Int,
    val name: String,
    val path: DownloadPath,
    val archiveEntry: String? = null,
)
