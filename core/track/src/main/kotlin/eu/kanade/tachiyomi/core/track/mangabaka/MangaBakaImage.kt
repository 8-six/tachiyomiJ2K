package eu.kanade.tachiyomi.core.track.mangabaka

import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.CoverCandidate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One of the extra covers (volume, season, ...) MangaBaka keeps for a series. */
@Serializable
@Suppress("LongParameterList") // One parameter per field of MangaBaka's image JSON that is read.
internal class MangaBakaImage(
    val id: Long,
    val type: String? = null,
    val language: String? = null,
    val index: String? = null,
    @SerialName("index_numeric") val indexNumeric: Double? = null,
    /** Free text of the uploader, like where the cover is from. */
    val note: String? = null,
    @SerialName("content_rating") val contentRating: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val image: ImageFile? = null,
) {
    /** The full size image, with its size where MangaBaka knows it. */
    val raw: MangaBakaItem.RawCover?
        get() = image?.raw

    /** The address of the full size image. */
    val url: String?
        get() = raw?.url

    /** Whether the cover is in [code]: "zh" also covers "zh-Hant". */
    fun matchesLanguage(code: String): Boolean {
        val language = language ?: return false

        return language.equals(code, ignoreCase = true) || language.startsWith("$code-", ignoreCase = true)
    }

    /** The cover as it is offered next to those of other trackers; null without an image. */
    fun toCandidate(): CoverCandidate? {
        val file = raw
        val url = file?.url ?: return null

        return CoverCandidate(
            url = url,
            width = file.width,
            height = file.height,
            type = type,
            index = index ?: indexNumeric?.toString(),
            language = language,
            note = note,
        )
    }

    @Serializable
    data class ImageFile(
        val raw: MangaBakaItem.RawCover? = null,
    )
}
