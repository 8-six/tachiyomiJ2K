package eu.kanade.tachiyomi.core.novel.highlight

/**
 * A highlighted passage of a novel chapter, with an optional note. [start] and [end] are offsets into the chapter's
 * plain text (see `NovelChapterContent`); [text] is the passage as it was when saved.
 */
data class NovelHighlight(
    val id: Long? = null,
    val chapterPath: String,
    val start: Int,
    val end: Int,
    val text: String,
    val color: NovelHighlightColor = NovelHighlightColor.YELLOW,
    val note: String? = null,
    val dateCreated: Long = 0,
)
