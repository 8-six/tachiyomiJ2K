package eu.kanade.tachiyomi.feature.reader.novel.state

/**
 * A request for the viewer to show [offset] of [chapterPath] at the top. Each request has a new [id], so the same
 * position can be asked for twice, for example after a font change moved the lines.
 */
data class NovelJump(
    val chapterPath: String,
    val offset: Long,
    val id: Long,
)
