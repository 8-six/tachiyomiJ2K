package eu.kanade.tachiyomi.novel.plugins

import kotlinx.serialization.Serializable

@Serializable
data class SourcePage(
    val chapters: List<NovelChapterItem> = emptyList(),
)
