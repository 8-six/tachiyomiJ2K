package eu.kanade.tachiyomi.core.track

import eu.kanade.tachiyomi.core.track.mangaupdates.MangaUpdatesText
import eu.kanade.tachiyomi.core.track.metadata.array
import eu.kanade.tachiyomi.core.track.metadata.double
import eu.kanade.tachiyomi.core.track.metadata.long
import eu.kanade.tachiyomi.core.track.metadata.obj
import eu.kanade.tachiyomi.core.track.metadata.text
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeList
import kotlinx.serialization.json.JsonObject

/**
 * Reads the series a tracker recommends for another one, for the work page's suggestions. Every field is optional:
 * an entry without a title is skipped instead of failing the whole list.
 */
object TrackRecommendations {
    // ComicK's image host, which its catalog gives only the file names of.
    private const val COMICK_COVER_URL = "https://meo.comick.pictures"

    private const val COMICK_COMIC_URL = "https://comick.dev/comic"

    private const val MANGA_UPDATES_NOVEL_SUFFIX = "(Novel)"

    private const val RECOMMENDATIONS = "recommendations"
    private const val ID = "id"
    private const val TITLE = "title"

    /** `data.Media.recommendations.nodes[].mediaRecommendation` of AniList's GraphQL answer; only manga are kept. */
    fun anilist(
        syncId: Int,
        response: JsonObject,
    ): List<TrackSearch> =
        response
            .obj("data")
            .obj("Media")
            .obj(RECOMMENDATIONS)
            .array("nodes")
            .asSequence()
            .mapNotNull { node -> node.obj().obj("mediaRecommendation") }
            // An entry without a type is kept, as J2K does.
            .filter { media -> media.text("type")?.equals("MANGA", ignoreCase = true) != false }
            .mapNotNull { media -> anilistEntry(syncId = syncId, media = media) }
            .toList()

    /** `recommendations[].node` of a MyAnimeList manga. */
    fun myAnimeList(
        syncId: Int,
        manga: JsonObject,
    ): List<TrackSearch> =
        manga
            .array(RECOMMENDATIONS)
            .asSequence()
            .mapNotNull { element -> element.obj().obj("node") }
            .mapNotNull { node -> myAnimeListEntry(syncId = syncId, node = node) }
            .toList()

    /** The readers' `recommendations` of a MangaUpdates series, then the ones from its categories. */
    fun mangaUpdates(
        syncId: Int,
        series: JsonObject,
    ): List<TrackSearch> =
        (series.array(RECOMMENDATIONS) + series.array("category_recommendations"))
            .asSequence()
            .mapNotNull { element -> element.obj() }
            .mapNotNull { recommendation -> mangaUpdatesEntry(syncId = syncId, recommendation = recommendation) }
            .toList()

    /** `comic.recommendations[].relates` of a ComicK catalog title, best voted first. */
    fun comicK(
        syncId: Int,
        response: JsonObject,
    ): List<TrackSearch> =
        (response.obj("comic") ?: response)
            .array(RECOMMENDATIONS)
            .asSequence()
            .mapNotNull { element -> element.obj() }
            .sortedByDescending { recommendation -> recommendation["total"].double() ?: 0.0 }
            .mapNotNull { recommendation -> recommendation.obj("relates") }
            .mapNotNull { relates -> comicKEntry(syncId = syncId, relates = relates) }
            .toList()

    private fun anilistEntry(
        syncId: Int,
        media: JsonObject,
    ): TrackSearch? =
        entry(
            syncId = syncId,
            mediaId = media[ID].long(),
            title = media.obj(TITLE).text("userPreferred"),
            coverUrl = media.obj("coverImage").text("large"),
            trackingUrl = media.text("siteUrl"),
        )

    private fun myAnimeListEntry(
        syncId: Int,
        node: JsonObject,
    ): TrackSearch? {
        val id = node[ID].long()
        val picture = node.obj("main_picture")

        return entry(
            syncId = syncId,
            mediaId = id,
            title = node.text(TITLE),
            coverUrl = picture.text("large") ?: picture.text("medium"),
            trackingUrl = id?.let { "${MyAnimeList.BASE_URL}/manga/$it" },
        )
    }

    private fun mangaUpdatesEntry(
        syncId: Int,
        recommendation: JsonObject,
    ): TrackSearch? {
        val name = recommendation.text("series_name")?.let(MangaUpdatesText::htmlDecode)

        return entry(
            syncId = syncId,
            mediaId = recommendation["series_id"].long(),
            // Novels are recommended too, and no manga source has them.
            title = name?.takeUnless { it.endsWith(MANGA_UPDATES_NOVEL_SUFFIX) },
            coverUrl = recommendation.obj("series_image").obj("url").text("original"),
            trackingUrl = recommendation.text("series_url"),
        )
    }

    private fun comicKEntry(
        syncId: Int,
        relates: JsonObject,
    ): TrackSearch? {
        val cover =
            relates
                .array("md_covers")
                .firstOrNull()
                .obj()
                .text("b2key")

        return entry(
            syncId = syncId,
            mediaId = null,
            title = relates.text(TITLE),
            coverUrl = cover?.let { "$COMICK_COVER_URL/$it" },
            trackingUrl = relates.text("slug")?.let { "$COMICK_COMIC_URL/$it" },
        )
    }

    private fun entry(
        syncId: Int,
        mediaId: Long?,
        title: String?,
        coverUrl: String?,
        trackingUrl: String?,
    ): TrackSearch? {
        title ?: return null

        return TrackSearch(
            track =
                Track(
                    syncId = syncId,
                    mediaId = mediaId ?: 0L,
                    title = title,
                    trackingUrl = trackingUrl.orEmpty(),
                ),
            coverUrl = coverUrl.orEmpty(),
        )
    }
}
