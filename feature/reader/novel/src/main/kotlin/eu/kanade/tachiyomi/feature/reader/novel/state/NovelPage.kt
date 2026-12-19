package eu.kanade.tachiyomi.feature.reader.novel.state

/** The character range and vertical band of the chapter layout one page shows. */
data class NovelPage(
    val start: Int,
    val end: Int,
    val top: Float,
    val bottom: Float,
)
