package eu.kanade.tachiyomi.core.track

import eu.kanade.tachiyomi.core.track.metadata.array
import eu.kanade.tachiyomi.core.track.metadata.long
import eu.kanade.tachiyomi.core.track.metadata.obj
import eu.kanade.tachiyomi.core.track.metadata.text
import kotlinx.serialization.json.JsonObject

/** Reads the series a tracker relates to another one. An entry without a title or relation type is skipped. */
object TrackRelations {
    /** `data.Media.relations.edges[]` of AniList's answer; only manga are kept, titled in English first as in J2K. */
    fun anilist(
        syncId: Int,
        response: JsonObject,
    ): List<TrackRelation> =
        response
            .obj("data")
            .obj("Media")
            .obj("relations")
            .array("edges")
            .mapNotNull { edge ->
                val kind = edge.obj().text("relationType")
                val node = edge.obj().obj("node")
                val title = node.obj("title")
                val name = title.text("english") ?: title.text("romaji")
                val isManga = node.text("type").equals("MANGA", ignoreCase = true)

                if (kind == null || name == null || !isManga) {
                    null
                } else {
                    TrackRelation(
                        syncId = syncId,
                        kind = kind.lowercase(),
                        title = name,
                        mediaId = node?.get("id").long() ?: 0L,
                        coverUrl = node.obj("coverImage").text("large").orEmpty(),
                        trackingUrl = node.text("siteUrl").orEmpty(),
                    )
                }
            }
}
