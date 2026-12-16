package eu.kanade.tachiyomi.core.track.kitsu

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerIds
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** An Algolia search of Kitsu's media index, with the attributes J2K asks for. */
@Serializable
internal data class KitsuSearchResponse(
    val hits: List<Hit>,
) {
    /** J2K's `KitsuSearchManga`. */
    @Serializable
    data class Hit(
        val id: Long,
        val canonicalTitle: String,
        val chapterCount: Int? = null,
        val subtype: String? = null,
        val posterImage: Poster? = null,
        val synopsis: String? = null,
        val startDate: Long? = null,
        val endDate: Long? = null,
    ) {
        val isNovel: Boolean
            get() = subtype == NOVEL_SUBTYPE

        fun toTrackSearch(zone: ZoneId = ZoneId.systemDefault()): TrackSearch =
            TrackSearch(
                track =
                    Track(
                        syncId = TrackerIds.KITSU,
                        mediaId = id,
                        title = canonicalTitle,
                        totalChapters = chapterCount ?: 0,
                        trackingUrl = KitsuApi.mangaUrl(id),
                    ),
                coverUrl = posterImage?.original.orEmpty(),
                summary = synopsis.orEmpty(),
                publishingStatus = if (endDate == null) "Publishing" else "Finished",
                publishingType = subtype.orEmpty(),
                startDate =
                    startDate
                        ?.let { dateFormatter.format(Instant.ofEpochSecond(it).atZone(zone)) }
                        .orEmpty(),
            )
    }

    /** The poster of a result; Kitsu sends null when there is none. */
    @Serializable
    data class Poster(
        val original: String? = null,
    )

    companion object {
        /** Kitsu files novels as manga of this subtype. */
        const val NOVEL_SUBTYPE = "novel"

        private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
    }
}
