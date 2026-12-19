package eu.kanade.tachiyomi.core.track.bangumi

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerIds
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A subject in the search results, with only the fields the tracker reads. */
@Serializable
data class Subject(
    val id: Long,
    @SerialName("name_cn") val nameCn: String,
    val name: String,
    val summary: String? = null,
    val date: String? = null,
    val images: SubjectImages? = null,
    val eps: Int = 0,
    val rating: SubjectRating? = null,
    val platform: String? = null,
)

/** The result as J2K shows it: the Chinese title first, with the original title above the summary. */
fun Subject.toTrackSearch(): TrackSearch {
    val text =
        if (nameCn.isNotBlank()) {
            "作品原名：$name" + summary?.let { "\n${it.trim()}" }.orEmpty()
        } else {
            summary?.trim().orEmpty()
        }

    return TrackSearch(
        track =
            Track(
                syncId = TrackerIds.BANGUMI,
                mediaId = id,
                title = nameCn.ifBlank { name },
                score = rating?.score?.toFloat() ?: NO_RATING,
                trackingUrl = "https://bangumi.tv/subject/$id",
                totalChapters = eps,
            ),
        coverUrl = images?.common.orEmpty(),
        summary = text,
        startDate = date.orEmpty(),
    )
}

// J2K's score for a subject nobody has rated.
private const val NO_RATING = -1f
