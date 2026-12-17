package eu.kanade.tachiyomi.core.track.anilist

import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.MetadataText
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.metadata.array
import eu.kanade.tachiyomi.core.track.metadata.bool
import eu.kanade.tachiyomi.core.track.metadata.int
import eu.kanade.tachiyomi.core.track.metadata.obj
import eu.kanade.tachiyomi.core.track.metadata.text
import kotlinx.serialization.json.JsonObject

/** Turns the `Media` object of AniList's GraphQL answer to [AnilistQueries.metadataQuery] into [TrackWorkMetadata]. */
object AniListMetadata {
    // A tag without a rank counts as fully relevant, as in J2K.
    private const val UNRANKED_TAG = 100

    /*
     * AniList also credits the staff of translated editions, with the language after the role: "Translator
     * (English)", "Touch-up Art & Lettering (English)". They are no authors or artists of the series.
     */
    private val localizationRole = Regex("""\(\s*\p{Lu}\p{Ll}+(?:,?\s+\p{Lu}\p{Ll}+)*\s*\)\s*$""")

    fun parse(
        media: JsonObject,
        options: MetadataOptions = MetadataOptions(),
    ): TrackWorkMetadata {
        val titles = media.obj("title")
        val english = titles.text("english")
        val romaji = titles.text("romaji")
        val native = titles.text("native")
        val title =
            MetadataText.pickTitle(order = options.titleOrder, english = english, romaji = romaji, native = native)
        val cover = media.obj("coverImage")
        val credits = credits(media)

        return TrackWorkMetadata(
            remoteId = media["id"].text()?.toLongOrNull(),
            title = title,
            coverUrl = cover.text("extraLarge") ?: cover.text("large"),
            description = MetadataText.cleanDescription(media.text("description")),
            authors = credits.authors(),
            artists = credits.artists(),
            tags = MetadataText.tags(media.array("genres").map { it.text() } + tags(media = media, options = options)),
            status = MetadataText.status(media.text("status")),
            alternativeTitles =
                MetadataText.alternativeTitles(
                    title = title,
                    values = listOf(english, romaji, native) + media.array("synonyms").map { it.text() },
                ),
            seriesType = TrackWorkMetadata.SeriesType.from(media.text("countryOfOrigin")),
        )
    }

    private fun credits(media: JsonObject): MetadataText.Credits {
        val credits = MetadataText.Credits()

        media.obj("staff").array("edges").forEach { element ->
            val edge = element.obj()
            val role = edge.text("role")

            if (role == null || !localizationRole.containsMatchIn(role)) {
                credits.add(
                    name =
                        edge
                            .obj("node")
                            .obj("name")
                            .text("full"),
                    role = role,
                )
            }
        }

        return credits
    }

    // The relevant tags, most relevant first; spoilers only when the user wants them.
    private fun tags(
        media: JsonObject,
        options: MetadataOptions,
    ): List<String?> =
        media
            .array("tags")
            .asSequence()
            .mapNotNull { it.obj() }
            .filter { tag -> !options.isHidingSpoilerTags || !tag.isSpoiler() }
            .filter { tag -> tag.relevance() >= options.minTagRank }
            .sortedByDescending { tag -> tag["rank"].int() ?: 0 }
            .map { tag -> tag.text("name") }
            .toList()

    private fun JsonObject.relevance(): Int = this["rank"].int() ?: UNRANKED_TAG

    private fun JsonObject.isSpoiler(): Boolean = this["isMediaSpoiler"].bool() || this["isGeneralSpoiler"].bool()
}
