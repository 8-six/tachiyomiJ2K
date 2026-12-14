package eu.kanade.tachiyomi.novel.plugins

import kotlinx.serialization.Serializable

@Serializable
data class SourceNovel(
    val name: String = "",
    val path: String = "",
    val cover: String? = null,
    val genres: String? = null,
    val summary: String? = null,
    val author: String? = null,
    val artist: String? = null,
    /** One of LNReader's NovelStatus values: "Ongoing", "Completed", "On Hiatus"... */
    val status: String? = null,
    val rating: Double? = null,
    val chapters: List<NovelChapterItem> = emptyList(),
    /** Set when the chapter list has more pages, read with `parsePage(path, page)`. */
    val totalPages: Int? = null,
)
