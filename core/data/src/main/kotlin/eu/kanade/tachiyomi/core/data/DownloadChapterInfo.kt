package eu.kanade.tachiyomi.core.data

/** What names one downloaded chapter's file: the titles and the group that released it, plus the chapter's order. */
data class DownloadChapterInfo(
    val workTitle: String,
    val chapterTitle: String,
    val scanlator: String?,
    val sourceOrder: Long,
)
