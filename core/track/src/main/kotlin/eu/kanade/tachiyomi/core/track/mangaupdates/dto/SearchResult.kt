package eu.kanade.tachiyomi.core.track.mangaupdates.dto

import kotlinx.serialization.Serializable

/** One hit of a search: the [record] of the series it found. */
@Serializable
data class SearchResult(
    val record: Record,
)
