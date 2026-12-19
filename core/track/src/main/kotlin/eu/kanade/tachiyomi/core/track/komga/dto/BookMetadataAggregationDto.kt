package eu.kanade.tachiyomi.core.track.komga.dto

import kotlinx.serialization.Serializable

/** What Komga aggregates from the books of a series. */
@Serializable
data class BookMetadataAggregationDto(
    val authors: List<AuthorDto> = emptyList(),
    val releaseDate: String?,
    val summary: String,
    val summaryNumber: String,
    val created: String,
    val lastModified: String,
)
