package eu.kanade.tachiyomi.core.track.comick

import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.MetadataText
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.CoverCandidate
import eu.kanade.tachiyomi.core.track.metadata.WorkPublishingStatus
import eu.kanade.tachiyomi.core.track.metadata.array
import eu.kanade.tachiyomi.core.track.metadata.bool
import eu.kanade.tachiyomi.core.track.metadata.int
import eu.kanade.tachiyomi.core.track.metadata.obj
import eu.kanade.tachiyomi.core.track.metadata.text
import kotlinx.serialization.json.JsonObject

/**
 * Turns the answer of `GET /v1.0/comic/{hid}/` of ComicK's public catalog into [TrackWorkMetadata], as J2K's
 * `ComicKMetadata`. Every field is optional: what is missing is null.
 *
 * The covers are the reason to use ComicK: they are listed with their size, and are often bigger than the ones of
 * other trackers.
 */
object ComicKMetadata {
    // Categories are voted on by users, only the ones several people agree on are kept.
    private const val MIN_CATEGORY_SCORE = 3

    // ComicK's publishing statuses.
    private const val STATUS_ONGOING = 1
    private const val STATUS_COMPLETED = 2
    private const val STATUS_CANCELLED = 3
    private const val STATUS_HIATUS = 4

    private const val ENGLISH = "en"

    // The romanized titles are in a language like "ko-ro".
    private const val ROMANIZED_SUFFIX = "-ro"

    private const val TITLE = "title"
    private const val NAME = "name"
    private const val SCORE = "score"

    /**
     * @param response the catalog's answer, with the title in `comic` and its people next to it.
     * @param options the title style and whether the cover of the latest volume is wanted.
     * @param trackerId the id of ComicK, which the covers are marked with.
     */
    fun parse(
        response: JsonObject,
        options: MetadataOptions = MetadataOptions(),
        trackerId: Int = 0,
    ): TrackWorkMetadata {
        val comic = response.obj("comic")
        val titles = comic.array("md_titles").mapNotNull { it.obj() }

        // Of the titles in a language the one ComicK marks as the default is the real one, the others are aliases.
        fun defaultTitle(isInLanguage: (String) -> Boolean): String? {
            val inLanguage = titles.filter { isInLanguage(it.text("lang").orEmpty()) }

            return (inLanguage.firstOrNull { it["is_default"].bool() } ?: inLanguage.firstOrNull()).text(TITLE)
        }

        val english = defaultTitle { it == ENGLISH }
        val romaji = defaultTitle { it.endsWith(ROMANIZED_SUFFIX) } ?: comic.text(TITLE)
        val native = comic.text("iso639_1")?.let { original -> defaultTitle { it == original } }
        val title =
            MetadataText.pickTitle(order = options.titleOrder, english = english, romaji = romaji, native = native)

        val covers =
            covers(
                covers = comic.array("md_covers").mapNotNull { it.obj() },
                isLatestWanted = options.isUsingComickLatestCover,
                trackerId = trackerId,
            )

        return TrackWorkMetadata(
            remoteId = comic.text("hid")?.takeIf { it.isHid() }?.asHidToLong(),
            title = title,
            coverUrl = covers.firstOrNull()?.url,
            covers = covers,
            description = MetadataText.cleanDescription(comic.text("desc")),
            authors = MetadataText.names(response.array("authors").map { it.obj().text(NAME) }),
            artists = MetadataText.names(response.array("artists").map { it.obj().text(NAME) }),
            tags = MetadataText.tags(genres(comic) + response.text("demographic") + categories(comic)),
            status = status(comic?.get("status").int()),
            alternativeTitles =
                MetadataText.alternativeTitles(
                    title = title,
                    values = titles.map { it.text(TITLE) } + comic.text(TITLE),
                ),
            seriesType = TrackWorkMetadata.SeriesType.from(comic.text("country")),
        )
    }

    private fun genres(comic: JsonObject?): List<String?> =
        comic.array("md_comic_md_genres").map { it.obj().obj("md_genres").text(NAME) }

    // The categories most agreed on first.
    private fun categories(comic: JsonObject?): List<String?> =
        comic
            .array("mu_comic_categories")
            .asSequence()
            .mapNotNull { it.obj() }
            .filter { it[SCORE].int() ?: 0 >= MIN_CATEGORY_SCORE }
            .sortedByDescending { it[SCORE].int() ?: 0 }
            .map { it.obj("mu_categories").text(TITLE) }
            .toList()

    // The cover to use first: the cover of the series, or the one of the latest volume. A volume cover is offered next
    // to it when it's wanted, so the better of the two can win.
    private fun covers(
        covers: List<JsonObject>,
        isLatestWanted: Boolean,
        trackerId: Int,
    ): List<CoverCandidate> {
        val primary = covers.firstOrNull { it["is_primary"].bool() } ?: covers.firstOrNull()
        // The newest of the sharpest: the latest volume may have a thumbnail only.
        val newest =
            covers
                .mapNotNull { cover -> cover.toCandidate(trackerId)?.takeIf { it.number != null } }
                .maxWithOrNull(compareBy({ it.quality }, { it.number }))
        val wanted = if (isLatestWanted) listOf(newest) else emptyList()

        return (wanted + primary?.toCandidate(trackerId)).filterNotNull().distinctBy { it.url }
    }

    private fun JsonObject.toCandidate(trackerId: Int): CoverCandidate? =
        text("b2key")?.let { key ->
            CoverCandidate(
                url = "${ComicKApi.COVER_URL}/$key",
                width = this["w"].int(),
                height = this["h"].int(),
                source = trackerId,
                index = text("vol"),
            )
        }

    private fun status(status: Int?): Int? =
        when (status) {
            STATUS_ONGOING -> WorkPublishingStatus.ONGOING
            STATUS_COMPLETED -> WorkPublishingStatus.COMPLETED
            STATUS_CANCELLED -> WorkPublishingStatus.CANCELLED
            STATUS_HIATUS -> WorkPublishingStatus.ON_HIATUS
            else -> null
        }
}
