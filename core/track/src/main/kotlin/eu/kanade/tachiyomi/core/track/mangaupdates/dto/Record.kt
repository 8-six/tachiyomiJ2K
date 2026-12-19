package eu.kanade.tachiyomi.core.track.mangaupdates.dto

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.mangaupdates.MangaUpdatesText
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A series as the search lists it. */
@Serializable
data class Record(
    @SerialName("series_id")
    val seriesId: Long? = null,
    val title: String? = null,
    val url: String? = null,
    val description: String? = null,
    val image: Image? = null,
    val type: String? = null,
    val year: String? = null,
    @SerialName("bayesian_rating")
    val bayesianRating: Double? = null,
    @SerialName("rating_votes")
    val ratingVotes: Int? = null,
    @SerialName("latest_chapter")
    val latestChapter: Int? = null,
)

/** This record as a search result of the tracker [syncId]. */
fun Record.toTrackSearch(syncId: Int): TrackSearch =
    TrackSearch(
        track =
            Track(
                syncId = syncId,
                mediaId = seriesId ?: 0L,
                title = title?.let(MangaUpdatesText::htmlDecode).orEmpty(),
                totalChapters = 0,
                trackingUrl = url.orEmpty(),
            ),
        coverUrl = image?.url?.original.orEmpty(),
        summary = description?.let(MangaUpdatesText::htmlDecode).orEmpty(),
        publishingStatus = "",
        // J2K wrote "null" here when the record had no type or year.
        publishingType = type.orEmpty(),
        startDate = year.orEmpty(),
    )
