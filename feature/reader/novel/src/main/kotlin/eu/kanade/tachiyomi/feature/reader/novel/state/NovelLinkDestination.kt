package eu.kanade.tachiyomi.feature.reader.novel.state

/** A chapter of the book that a link leads to, and the [anchor] in it to show, if the link names one. */
data class NovelLinkDestination(
    val chapterPath: String,
    val anchor: String?,
)
