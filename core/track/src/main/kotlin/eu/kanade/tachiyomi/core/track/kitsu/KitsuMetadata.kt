package eu.kanade.tachiyomi.core.track.kitsu

import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.MetadataText
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.metadata.array
import eu.kanade.tachiyomi.core.track.metadata.obj
import eu.kanade.tachiyomi.core.track.metadata.text
import kotlinx.serialization.json.JsonObject

/** Turns Kitsu's `GET /manga/{id}?include=categories,mangaStaff.person` into [TrackWorkMetadata]. */
object KitsuMetadata {
    private const val ATTRIBUTES = "attributes"
    private const val CANONICAL_TITLE = "canonicalTitle"

    fun parse(
        response: JsonObject,
        options: MetadataOptions = MetadataOptions(),
    ): TrackWorkMetadata {
        val data = response.obj("data")
        val attributes = data.obj(ATTRIBUTES)
        val titles = attributes.obj("titles")
        val included = response.array("included").mapNotNull { it.obj() }

        val english = titles.text("en") ?: titles.text("en_us")
        val romaji =
            titles.text("en_jp") ?: titles.text("en_kr") ?: titles.text("en_cn") ?: attributes.text(CANONICAL_TITLE)
        val native = titles.text("ja_jp") ?: titles.text("ko_kr") ?: titles.text("zh_cn")
        val title =
            MetadataText.pickTitle(order = options.titleOrder, english = english, romaji = romaji, native = native)
                ?: attributes.text(CANONICAL_TITLE)
        val poster = attributes.obj("posterImage")
        val credits = credits(included)

        return TrackWorkMetadata(
            remoteId = data.text("id")?.toLongOrNull(),
            title = title,
            coverUrl = poster.text("original") ?: poster.text("large"),
            description = MetadataText.cleanDescription(attributes.text("synopsis")),
            authors = credits.authors(),
            artists = credits.artists(),
            tags = MetadataText.tags(included.ofType("categories").map { it.obj(ATTRIBUTES).text("title") }),
            status = MetadataText.status(attributes.text("status")),
            alternativeTitles =
                MetadataText.alternativeTitles(
                    title = title,
                    values = listOf(english, romaji, native) + attributes.array("abbreviatedTitles").map { it.text() },
                ),
            seriesType = TrackWorkMetadata.SeriesType.from(attributes.text("subtype") ?: attributes.text("mangaType")),
        )
    }

    // The staff entries point at the included people by id.
    private fun credits(included: List<JsonObject>): MetadataText.Credits {
        val people = included.ofType("people").associate { it.text("id") to it.obj(ATTRIBUTES).text("name") }
        val credits = MetadataText.Credits()

        included.ofType("mangaStaff").forEach { staff ->
            val personId =
                staff
                    .obj("relationships")
                    .obj("person")
                    .obj("data")
                    .text("id")

            credits.add(name = people[personId], role = staff.obj(ATTRIBUTES).text("role"))
        }

        return credits
    }

    private fun List<JsonObject>.ofType(type: String): List<JsonObject> = filter { it.text("type") == type }
}
