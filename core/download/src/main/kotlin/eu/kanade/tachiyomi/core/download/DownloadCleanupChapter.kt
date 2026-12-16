package eu.kanade.tachiyomi.core.download

data class DownloadCleanupChapter(
    val chapter: DownloadChapter,
    val isRead: Boolean = false,
)
