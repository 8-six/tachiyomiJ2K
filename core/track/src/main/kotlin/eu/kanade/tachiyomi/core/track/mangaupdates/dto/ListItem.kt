package eu.kanade.tachiyomi.core.track.mangaupdates.dto

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.mangaupdates.MangaUpdates
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A series in one of the user's lists. */
@Serializable
data class ListItem(
    val series: Series? = null,
    @SerialName("list_id")
    val listId: Int? = null,
    val status: Status? = null,
    val priority: Int? = null,
)

/** [track] with the list and the chapter of this entry. */
fun ListItem.copyTo(track: Track): Track =
    track.copy(
        status = listId ?: MangaUpdates.READING_LIST,
        lastChapterRead = status?.chapter?.toFloat() ?: 0f,
    )
