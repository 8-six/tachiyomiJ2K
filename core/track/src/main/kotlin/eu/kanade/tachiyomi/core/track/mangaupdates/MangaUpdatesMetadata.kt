package eu.kanade.tachiyomi.core.track.mangaupdates

import eu.kanade.tachiyomi.core.track.metadata.MetadataText
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.metadata.WorkPublishingStatus
import eu.kanade.tachiyomi.core.track.metadata.array
import eu.kanade.tachiyomi.core.track.metadata.bool
import eu.kanade.tachiyomi.core.track.metadata.int
import eu.kanade.tachiyomi.core.track.metadata.long
import eu.kanade.tachiyomi.core.track.metadata.obj
import eu.kanade.tachiyomi.core.track.metadata.text
import kotlinx.serialization.json.JsonObject

/**
 * Turns MangaUpdates' `GET /v1/series/{id}` into [TrackWorkMetadata], as J2K's `MangaUpdatesMetadata`.
 *
 * MangaUpdates escapes HTML in its names, as in "The Extra&#039;s Academy": titles, people, genres and categories are
 * decoded as the search results are, where J2K kept the entities.
 */
object MangaUpdatesMetadata {
    // Categories are submitted and voted on by users: only the ones several people agree on are kept.
    private const val MIN_CATEGORY_VOTES = 3

    private const val VOTES = "votes"

    private val statusInText =
        Regex("""\((ongoing|complete|completed|hiatus|cancelled|discontinued)\)""", RegexOption.IGNORE_CASE)

    fun parse(series: JsonObject): TrackWorkMetadata {
        val title = series.decoded("title")

        val credits = MetadataText.Credits()

        series.array("authors").forEach { author ->
            credits.add(name = author.obj().decoded("name"), role = author.obj().text("type"))
        }

        val genres = series.array("genres").map { it.obj().decoded("genre") }
        val categories =
            series
                .array("categories")
                .asSequence()
                .mapNotNull { it.obj() }
                .filter { it.votes() >= MIN_CATEGORY_VOTES }
                .sortedByDescending { it.votes() }
                .map { it.decoded("category") }
                .toList()

        return TrackWorkMetadata(
            remoteId = series["series_id"].long(),
            title = title,
            coverUrl =
                series
                    .obj("image")
                    .obj("url")
                    .text("original"),
            description = MetadataText.cleanDescription(series.text("description")),
            authors = credits.authors(),
            artists = credits.artists(),
            tags = MetadataText.tags(genres + categories),
            status = status(series),
            alternativeTitles =
                MetadataText.alternativeTitles(
                    title = title,
                    values = series.array("associated").map { it.obj().decoded("title") },
                ),
            seriesType = TrackWorkMetadata.SeriesType.from(series.text("type")),
        )
    }

    // The completed flag, else the status in brackets at the end of the free text, like "86 Chapters (Ongoing)".
    private fun status(series: JsonObject): Int? {
        if (series["completed"].bool()) return WorkPublishingStatus.COMPLETED

        val match = statusInText.findAll(series.text("status").orEmpty()).lastOrNull()

        return MetadataText.status(match?.run { groupValues[1] })
    }

    private fun JsonObject.votes(): Int = this[VOTES].int() ?: 0

    private fun JsonObject?.decoded(key: String): String? =
        text(key)?.let { MangaUpdatesText.htmlDecode(it).ifEmpty { null } }
}
