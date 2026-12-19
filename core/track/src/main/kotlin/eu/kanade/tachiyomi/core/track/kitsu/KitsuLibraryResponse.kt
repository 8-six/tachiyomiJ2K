package eu.kanade.tachiyomi.core.track.kitsu

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackerIds
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A search of the user's library entries with their manga included. */
@Serializable
internal data class KitsuLibraryResponse(
    val data: List<Entry>,
    val included: List<Manga> = emptyList(),
) {
    /** The first entry as a track, or null when there is none or its manga isn't included (removed upstream). */
    val track: Track?
        get() {
            val entry = data.firstOrNull()
            val manga = included.firstOrNull()

            return if (entry == null || manga == null) null else entry.toTrack(manga)
        }

    /** A library entry. Its [id] is what J2K keeps as the track's `media_id`. */
    @Serializable
    data class Entry(
        val id: Long,
        val attributes: Attributes,
    ) {
        /** J2K's `KitsuLibManga`. An unknown status is an [IllegalArgumentException]. */
        fun toTrack(manga: Manga): Track =
            Track(
                syncId = TrackerIds.KITSU,
                mediaId = id,
                libraryId = id,
                title = manga.attributes.canonicalTitle,
                totalChapters = manga.attributes.chapterCount ?: 0,
                trackingUrl = KitsuApi.mangaUrl(manga.id),
                status = kitsuStatus(attributes.status) ?: throw IllegalArgumentException("Unknown Kitsu status"),
                score = attributes.ratingTwenty?.let { it / KITSU_RATING_PER_POINT.toFloat() } ?: 0f,
                lastChapterRead = attributes.progress.toFloat(),
                startedReadingDate = KitsuDateHelper.parse(attributes.startedAt),
                finishedReadingDate = KitsuDateHelper.parse(attributes.finishedAt),
                isPrivate = attributes.isPrivate,
            )
    }

    @Serializable
    data class Attributes(
        val status: String,
        val progress: Int,
        val ratingTwenty: Int? = null,
        val startedAt: String? = null,
        val finishedAt: String? = null,
        @SerialName("private") val isPrivate: Boolean = false,
    )

    @Serializable
    data class Manga(
        val id: Long,
        val attributes: MangaAttributes,
    )

    @Serializable
    data class MangaAttributes(
        val canonicalTitle: String,
        val chapterCount: Int? = null,
    )
}
