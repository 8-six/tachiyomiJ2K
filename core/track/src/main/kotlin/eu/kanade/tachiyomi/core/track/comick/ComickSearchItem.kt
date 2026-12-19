package eu.kanade.tachiyomi.core.track.comick

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val NO_RATING = -1f
private const val STATUS_ONGOING = 1
private const val STATUS_COMPLETED = 2
private const val STATUS_CANCELLED = 3
private const val STATUS_HIATUS = 4

/**
 * A title of a search or a lookup. [status] is the publishing status: 1 ongoing, 2 completed, 3 cancelled, 4 hiatus.
 */
@Serializable
internal data class ComickSearchItem(
    val hid: String,
    val title: String,
    val year: Int? = null,
    val description: String? = null,
    val status: Int? = null,
    @SerialName("bayesian_rating") val bayesianRating: Double? = null,
    @SerialName("cover_url") val coverUrl: String? = null,
    val country: String? = null,
    val url: String,
) {
    fun toTrackSearch(syncId: Int): TrackSearch =
        TrackSearch(
            track =
                Track(
                    syncId = syncId,
                    mediaId = hid.asHidToLong(),
                    title = title,
                    trackingUrl = url,
                    score = bayesianRating?.toFloat() ?: NO_RATING,
                ),
            coverUrl = coverUrl.orEmpty(),
            summary = description.orEmpty(),
            publishingStatus = publishingStatusName(status),
            publishingType = publishingTypeName(country),
            startDate = year?.toString().orEmpty(),
        )
}

// Unknown values show as nothing instead of breaking the search.
private fun publishingStatusName(status: Int?): String =
    when (status) {
        STATUS_ONGOING -> "Ongoing"
        STATUS_COMPLETED -> "Completed"
        STATUS_CANCELLED -> "Cancelled"
        STATUS_HIATUS -> "Hiatus"
        else -> ""
    }

private fun publishingTypeName(country: String?): String =
    when (country) {
        "kr" -> "Manhwa"
        "cn" -> "Manhua"
        "fr" -> "Manfra"
        else -> "Manga"
    }
