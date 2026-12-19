package eu.kanade.tachiyomi.core.track.komga.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The metadata of a Komga series: the tracker shows its [title], [summary] and publishing [status]. */
@Serializable
data class SeriesMetadataDto(
    val status: String,
    val created: String?,
    val lastModified: String?,
    val title: String,
    val titleSort: String,
    val summary: String,
    @SerialName("summaryLock")
    val isSummaryLocked: Boolean,
    val readingDirection: String,
    @SerialName("readingDirectionLock")
    val isReadingDirectionLocked: Boolean,
    val publisher: String,
    @SerialName("publisherLock")
    val isPublisherLocked: Boolean,
    val ageRating: Int?,
    @SerialName("ageRatingLock")
    val isAgeRatingLocked: Boolean,
    val language: String,
    @SerialName("languageLock")
    val isLanguageLocked: Boolean,
    val genres: Set<String>,
    @SerialName("genresLock")
    val isGenresLocked: Boolean,
    val tags: Set<String>,
    @SerialName("tagsLock")
    val isTagsLocked: Boolean,
)
