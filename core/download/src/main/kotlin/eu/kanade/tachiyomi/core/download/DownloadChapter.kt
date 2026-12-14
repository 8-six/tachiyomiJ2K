package eu.kanade.tachiyomi.core.download

data class DownloadChapter(
    val path: String,
    val title: String,
    val scanlator: String? = null,
    val sourceOrder: Long = 0L,
)
