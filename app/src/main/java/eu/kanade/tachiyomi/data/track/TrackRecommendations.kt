package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.data.track.comick.ComicKApi
import eu.kanade.tachiyomi.data.track.model.TrackSearch
import eu.kanade.tachiyomi.util.lang.htmlDecode
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

// 8SIX -->

/**
 * Reads the series a tracker recommends for another one, for the manga page's suggestions. Every field is optional:
 * an entry without a title is skipped instead of failing the whole list.
 */
object TrackRecommendations {
    private fun JsonElement?.obj() = this as? JsonObject

    private fun JsonElement?.arr() = (this as? JsonArray).orEmpty()

    private fun JsonElement?.str() = (this as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    private fun JsonElement?.long() = (this as? kotlinx.serialization.json.JsonPrimitive)?.longOrNull

    private fun entry(
        serviceId: Int,
        id: Long?,
        title: String?,
        cover: String?,
        url: String?,
    ): TrackSearch? {
        title ?: return null
        return TrackSearch.create(serviceId).apply {
            media_id = id ?: 0L
            this.title = title
            cover_url = cover.orEmpty()
            tracking_url = url.orEmpty()
        }
    }

    /** `data.Media.recommendations.nodes[].mediaRecommendation` of AniList's GraphQL answer. */
    fun anilist(
        serviceId: Int,
        response: JsonObject,
    ): List<TrackSearch> =
        response["data"]
            .obj()
            ?.get("Media")
            .obj()
            ?.get("recommendations")
            .obj()
            ?.get("nodes")
            .arr()
            .mapNotNull { node ->
                val media = node.obj()?.get("mediaRecommendation").obj() ?: return@mapNotNull null
                if (media["type"].str()?.equals("MANGA", true) == false) return@mapNotNull null
                entry(
                    serviceId,
                    media["id"].long(),
                    media["title"].obj()?.get("userPreferred").str(),
                    media["coverImage"].obj()?.get("large").str(),
                    media["siteUrl"].str(),
                )
            }

    /** `recommendations[].node` of a MyAnimeList manga. */
    fun myAnimeList(
        serviceId: Int,
        manga: JsonObject,
    ): List<TrackSearch> =
        manga["recommendations"].arr().mapNotNull { element ->
            val node = element.obj()?.get("node").obj() ?: return@mapNotNull null
            val id = node["id"].long()
            val picture = node["main_picture"].obj()
            entry(
                serviceId,
                id,
                node["title"].str(),
                picture?.get("large").str() ?: picture?.get("medium").str(),
                id?.let { "https://myanimelist.net/manga/$it" },
            )
        }

    /** The readers' `recommendations` of a MangaUpdates series, then the ones from its categories. */
    fun mangaUpdates(
        serviceId: Int,
        series: JsonObject,
    ): List<TrackSearch> =
        (series["recommendations"].arr() + series["category_recommendations"].arr())
            .mapNotNull { element ->
                val rec = element.obj() ?: return@mapNotNull null
                // Novels are recommended too, and no manga source has them
                if (rec["series_name"].str()?.endsWith("(Novel)") == true) return@mapNotNull null
                entry(
                    serviceId,
                    rec["series_id"].long(),
                    rec["series_name"].str()?.htmlDecode(),
                    rec["series_image"]
                        .obj()
                        ?.get("url")
                        .obj()
                        ?.get("original")
                        .str(),
                    rec["series_url"].str(),
                )
            }

    /** `comic.recommendations[].relates` of a ComicK title, best voted first. */
    fun comicK(
        serviceId: Int,
        response: JsonObject,
    ): List<TrackSearch> {
        val comic = response["comic"].obj() ?: response
        return comic["recommendations"]
            .arr()
            .mapNotNull { it.obj() }
            .sortedByDescending { it["total"]?.jsonPrimitive?.doubleOrNull ?: 0.0 }
            .mapNotNull { rec ->
                val relates = rec["relates"].obj() ?: return@mapNotNull null
                val cover =
                    relates["md_covers"]
                        .arr()
                        .firstOrNull()
                        .obj()
                        ?.get("b2key")
                        .str()
                entry(
                    serviceId,
                    null,
                    relates["title"].str(),
                    cover?.let { "${ComicKApi.COVER_URL}/$it" },
                    relates["slug"].str()?.let { "https://comick.io/comic/$it" },
                )
            }
    }
}
// 8SIX <--
