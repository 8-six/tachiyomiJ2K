package eu.kanade.tachiyomi.core.track.mangabaka

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** An entry of the user's library. [state] is one of MangaBaka's status names, see [statusFromApi]. */
@Serializable
internal data class MangaBakaListEntry(
    val state: String,
    @SerialName("start_date") val startDate: String? = null,
    @SerialName("finish_date") val finishDate: String? = null,
    @SerialName("progress_chapter") val progressChapter: Double? = null,
    val rating: Int? = null,
    @SerialName("is_private") val isPrivate: Boolean = false,
)
