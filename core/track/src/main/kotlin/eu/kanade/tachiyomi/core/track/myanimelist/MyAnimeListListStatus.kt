package eu.kanade.tachiyomi.core.track.myanimelist

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** An entry of the user's list, as MyAnimeList sends `my_list_status` and answers an update. */
@Serializable
internal data class MyAnimeListListStatus(
    val status: String,
    @SerialName("is_rereading") val isRereading: Boolean,
    @SerialName("num_chapters_read") val numChaptersRead: Float,
    val score: Int,
    @SerialName("start_date") val startDate: String = "",
    @SerialName("finish_date") val finishDate: String = "",
)
