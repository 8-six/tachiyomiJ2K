package eu.kanade.tachiyomi.core.novel.document

import kotlinx.serialization.Serializable

@Serializable
data class NovelLocation(
    val chapter: ChapterKey,
    val offset: Int,
    val revision: String? = null,
    val context: AnchorContext? = null,
)
