package eu.kanade.tachiyomi.core.novel.document

import kotlinx.serialization.Serializable

@Serializable
data class ChapterKey(
    val sourceId: Long,
    val novelPath: String,
    val chapterPath: String,
)
