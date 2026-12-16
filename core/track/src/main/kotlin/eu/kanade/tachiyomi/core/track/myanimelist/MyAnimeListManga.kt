package eu.kanade.tachiyomi.core.track.myanimelist

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A manga of MyAnimeList with the fields a request asked for; the others keep their defaults. */
@Serializable
internal data class MyAnimeListManga(
    val id: Long,
    val title: String,
    val synopsis: String = "",
    @SerialName("num_chapters") val numChapters: Int = 0,
    @SerialName("main_picture") val mainPicture: Picture? = null,
    val status: String = "",
    @SerialName("media_type") val mediaType: String = "",
    @SerialName("start_date") val startDate: String = "",
    @SerialName("my_list_status") val myListStatus: MyAnimeListListStatus? = null,
) {
    @Serializable
    data class Picture(
        val large: String = "",
    )
}
