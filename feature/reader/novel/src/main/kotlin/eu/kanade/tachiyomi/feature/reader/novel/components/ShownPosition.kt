package eu.kanade.tachiyomi.feature.reader.novel.components

/** The first visible character of a scrolled text. */
internal data class ShownPosition(
    val chapterPath: String,
    val offset: Long,
)
