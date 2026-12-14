package eu.kanade.tachiyomi.source.local

import kotlinx.serialization.Serializable

/** The details.json file of a title. Every field is optional, and unknown fields are ignored. */
@Serializable
internal data class MangaJson(
    val title: String? = null,
    val author: String? = null,
    val artist: String? = null,
    val description: String? = null,
    val genre: List<String>? = null,
    val status: Int? = null,
    val lang: String? = null,
)
