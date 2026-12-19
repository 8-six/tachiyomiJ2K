package eu.kanade.tachiyomi.feature.reader.novel.state

/**
 * A chapter of the work in the table of contents, in reading order. [heading] is the heading that opens the chapter,
 * known once the chapter has been loaded, for chapters whose stored [title] is only a number or a path.
 */
data class NovelTocEntry(
    val chapterPath: String,
    val title: String,
    val heading: String? = null,
)
