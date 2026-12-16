package eu.kanade.tachiyomi.core.track.shikimori

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A manga of `/api/mangas`, with the fields J2K reads. */
@Serializable
internal data class ShikimoriManga(
    val id: Long,
    val name: String,
    val url: String,
    val chapters: Int = 0,
    val image: Image? = null,
    val status: String? = null,
    val kind: String? = null,
    @SerialName("aired_on")
    val airedOn: String? = null,
) {
    @Serializable
    data class Image(
        val preview: String? = null,
    )
}
