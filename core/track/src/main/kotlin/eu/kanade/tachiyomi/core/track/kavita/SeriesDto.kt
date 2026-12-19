package eu.kanade.tachiyomi.core.track.kavita

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A series of a Kavita server, as `GET /api/Series/{id}` answers it. [userRating] is a decimal, as Kavita sends
 * half stars; J2K read it as a whole number, which failed on a rating like 4.5.
 */
@Serializable
data class SeriesDto(
    val id: Int,
    val name: String,
    val originalName: String = "",
    @SerialName("thumbnail_url")
    val thumbnailUrl: String? = "",
    val localizedName: String? = "",
    val sortName: String? = "",
    val pages: Int,
    @SerialName("coverImageLocked")
    val isCoverImageLocked: Boolean = true,
    val pagesRead: Int,
    val userRating: Float? = 0f,
    val userReview: String? = "",
    val format: Int,
    val created: String? = "",
    val libraryId: Int,
    val libraryName: String? = "",
)
