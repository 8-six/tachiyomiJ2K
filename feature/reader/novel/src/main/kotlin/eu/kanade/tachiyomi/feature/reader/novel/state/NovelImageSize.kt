package eu.kanade.tachiyomi.feature.reader.novel.state

/** The pixel size of an illustration, read from its file header or declared by its HTML. */
data class NovelImageSize(
    val width: Int,
    val height: Int,
)
