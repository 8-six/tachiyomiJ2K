package eu.kanade.tachiyomi.core.track.mangaupdates.dto

import kotlinx.serialization.Serializable

/** The answer of `POST /v1/series/search`. */
@Serializable
data class SearchResponse(
    val results: List<SearchResult> = emptyList(),
)
