package eu.kanade.tachiyomi.core.novel.document

/** The chapter a source loads: its source URL and display name. */
data class NovelChapterRef(
    val url: String,
    val name: String,
)
