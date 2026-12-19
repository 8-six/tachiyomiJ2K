package eu.kanade.tachiyomi.core.track.bangumi

import kotlinx.serialization.Serializable

/** A page of subject search results. */
@Serializable
data class SearchResult(
    val total: Int = 0,
    val limit: Int = 0,
    val offset: Int = 0,
    val data: List<Subject> = emptyList(),
)
