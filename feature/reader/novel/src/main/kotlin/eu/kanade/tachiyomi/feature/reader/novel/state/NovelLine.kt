package eu.kanade.tachiyomi.feature.reader.novel.state

/** One laid out line: its character range, its vertical bounds in pixels, and whether it shows only white space. */
data class NovelLine(
    val start: Int,
    val end: Int,
    val top: Float,
    val bottom: Float,
    val isBlank: Boolean,
)
