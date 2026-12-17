package eu.kanade.tachiyomi.core.track.shikimori

import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.MetadataText
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.metadata.array
import eu.kanade.tachiyomi.core.track.metadata.long
import eu.kanade.tachiyomi.core.track.metadata.obj
import eu.kanade.tachiyomi.core.track.metadata.text
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/**
 * Turns Shikimori's `GET /api/mangas/{id}` and `GET /api/mangas/{id}/roles` into [TrackWorkMetadata], as J2K's
 * `ShikimoriMetadata`. Image paths are relative to the site, [baseUrl].
 */
object ShikimoriMetadata {
    // Shikimori's placeholder for a work without a cover, which is no cover at all.
    private const val MISSING_IMAGE = "/assets/globals/missing"

    fun parse(
        manga: JsonObject,
        roles: JsonArray = JsonArray(emptyList()),
        baseUrl: String = Shikimori.BASE_URL,
    ): TrackWorkMetadata {
        val romaji = manga.text("name")
        val english = manga.array("english").firstNotNullOfOrNull { it.text() }
        val native = manga.array("japanese").firstNotNullOfOrNull { it.text() }
        val title =
            MetadataText
                .pickTitle(style = MetadataOptions.TITLE_AUTO, english = english, romaji = romaji, native = native)

        val credits = MetadataText.Credits()

        roles.forEach { entry ->
            // A role is a person or a character; only people made the work.
            val name = entry.obj().obj("person").text("name")

            if (name != null) {
                entry.obj().array("roles").forEach { role -> credits.add(name = name, role = role.text()) }
            }
        }

        return TrackWorkMetadata(
            remoteId = manga["id"].long(),
            title = title,
            coverUrl = coverUrl(image = manga.obj("image").text("original"), baseUrl = baseUrl.trimEnd('/')),
            description = MetadataText.cleanDescription(manga.text("description_html") ?: manga.text("description")),
            authors = credits.authors(),
            artists = credits.artists(),
            tags = MetadataText.tags(manga.array("genres").map { it.obj().text("name") }),
            status = MetadataText.status(manga.text("status")),
            alternativeTitles =
                MetadataText.alternativeTitles(
                    title = title,
                    values =
                        listOf(english, romaji, native, manga.text("russian")) +
                            manga.array("synonyms").map { it.text() },
                ),
            seriesType = TrackWorkMetadata.SeriesType.from(manga.text("kind")),
        )
    }

    private fun coverUrl(
        image: String?,
        baseUrl: String,
    ): String? =
        when {
            image == null || image.startsWith(MISSING_IMAGE) -> null
            image.startsWith("http") -> image
            else -> baseUrl + image
        }
}
