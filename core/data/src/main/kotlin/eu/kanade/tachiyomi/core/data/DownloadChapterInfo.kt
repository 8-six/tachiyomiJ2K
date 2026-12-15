package eu.kanade.tachiyomi.core.data

/** Work and chapter titles plus chapter order for locating one downloaded chapter. */
data class DownloadChapterInfo(
    val workTitle: String,
    val chapterTitle: String,
    val sourceOrder: Long,
)
