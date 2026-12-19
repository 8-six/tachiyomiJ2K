package eu.kanade.tachiyomi.core.track.myanimelist

import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.MetadataText
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.metadata.array
import eu.kanade.tachiyomi.core.track.metadata.obj
import eu.kanade.tachiyomi.core.track.metadata.text
import kotlinx.serialization.json.JsonObject

/** Turns MyAnimeList's `GET /v2/manga/{id}` with the [FIELDS] it needs into [TrackWorkMetadata]. */
object MyAnimeListMetadata {
    const val FIELDS =
        "id,title,alternative_titles,synopsis,main_picture,status,media_type,genres,authors{first_name,last_name}"

    fun parse(
        manga: JsonObject,
        options: MetadataOptions = MetadataOptions(),
    ): TrackWorkMetadata {
        val alternatives = manga.obj("alternative_titles")
        val romaji = manga.text("title")
        val english = alternatives.text("en")
        val native = alternatives.text("ja")
        val title =
            MetadataText.pickTitle(order = options.titleOrder, english = english, romaji = romaji, native = native)
        val picture = manga.obj("main_picture")
        val credits = MetadataText.Credits()

        manga.array("authors").forEach { element ->
            val entry = element.obj()
            val person = entry.obj("node")
            val name = listOfNotNull(person.text("first_name"), person.text("last_name")).joinToString(" ")

            credits.add(name = MetadataText.names(name), role = entry.text("role"))
        }

        return TrackWorkMetadata(
            remoteId = manga["id"].text()?.toLongOrNull(),
            title = title,
            coverUrl = picture.text("large") ?: picture.text("medium"),
            description = MetadataText.cleanDescription(manga.text("synopsis")),
            authors = credits.authors(),
            artists = credits.artists(),
            tags = MetadataText.tags(manga.array("genres").map { it.obj().text("name") }),
            status = MetadataText.status(manga.text("status")),
            alternativeTitles =
                MetadataText.alternativeTitles(
                    title = title,
                    values = listOf(english, romaji, native) + alternatives.array("synonyms").map { it.text() },
                ),
            seriesType = TrackWorkMetadata.SeriesType.from(manga.text("media_type")),
        )
    }
}
