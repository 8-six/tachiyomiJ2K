package eu.kanade.tachiyomi.core.track.bangumi

import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.MetadataText
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.metadata.array
import eu.kanade.tachiyomi.core.track.metadata.int
import eu.kanade.tachiyomi.core.track.metadata.long
import eu.kanade.tachiyomi.core.track.metadata.obj
import eu.kanade.tachiyomi.core.track.metadata.text
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** Turns Bangumi's `GET /v0/subjects/{id}` into [TrackWorkMetadata], as J2K's `BangumiMetadata`. */
object BangumiMetadata {
    private const val MAX_TAGS = 20

    // The infobox keys that name who wrote the work and who drew it.
    private val authorKeys = setOf("作者", "原作", "脚本", "原著")
    private val artistKeys = setOf("作画", "插图", "插画", "作画/原作")

    // Users tag most manga with the media type itself, which says nothing about the work.
    private const val MEDIA_TYPE_TAG = "漫画"

    /** The title is the Chinese one unless the user prefers native titles; Bangumi has no English or romaji one. */
    fun parse(
        subject: JsonObject,
        options: MetadataOptions = MetadataOptions(),
    ): TrackWorkMetadata {
        val native = subject.text("name")
        val chinese = subject.text("name_cn")
        val title =
            if (options.titleOrder.firstOrNull() ==
                MetadataOptions.TITLE_NATIVE
            ) {
                native ?: chinese
            } else {
                chinese ?: native
            }

        val authors = mutableListOf<String>()
        val artists = mutableListOf<String>()

        subject.array("infobox").forEach { entry ->
            val values = infoboxValues(entry.obj()?.get("value"))

            when (entry.obj().text("key")) {
                in authorKeys -> authors += values
                in artistKeys -> artists += values
            }
        }

        val images = subject.obj("images")

        // Bangumi writes Windows line ends, which would keep its runs of blank lines from being folded.
        val summary = subject.text("summary")?.replace(oldValue = "\r\n", newValue = "\n")

        return TrackWorkMetadata(
            remoteId = subject["id"].long(),
            title = title,
            coverUrl = images.text("large") ?: images.text("common"),
            description = MetadataText.cleanDescription(summary),
            authors = MetadataText.names(authors),
            artists = MetadataText.names(artists),
            tags = tags(subject),
            alternativeTitles = MetadataText.alternativeTitles(title = title, values = listOf(native, chinese)),
        )
    }

    // The tags most users agree on first.
    private fun tags(subject: JsonObject): List<String>? {
        val names =
            subject
                .array("tags")
                .asSequence()
                .mapNotNull { it.obj() }
                .sortedByDescending { it["count"].int() ?: 0 }
                .mapNotNull { it.text("name") }
                .filterNot { it == MEDIA_TYPE_TAG }

        return MetadataText.tags(names.asIterable())?.take(MAX_TAGS)
    }

    // A value of the infobox is a string or a list of `{ "v": ... }`.
    private fun infoboxValues(value: JsonElement?): List<String> =
        value.text()?.let { listOf(it) } ?: value.array().mapNotNull { it.obj().text("v") }
}
