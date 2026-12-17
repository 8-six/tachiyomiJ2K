package eu.kanade.tachiyomi.feature.reader.novel.state

/** A chapter of the work in the table of contents, in reading order. */
data class NovelTocEntry(
    val chapterPath: String,
    val title: String,
)
