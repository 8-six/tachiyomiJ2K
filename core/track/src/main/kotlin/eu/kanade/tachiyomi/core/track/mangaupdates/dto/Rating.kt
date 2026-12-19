package eu.kanade.tachiyomi.core.track.mangaupdates.dto

import eu.kanade.tachiyomi.core.track.Track
import kotlinx.serialization.Serializable

/** The user's own rating of a series, 1.0 to 10.0. */
@Serializable
data class Rating(
    val rating: Float? = null,
)

/** [track] with this rating as its score, 0 when there is none. */
fun Rating.copyTo(track: Track): Track = track.copy(score = rating ?: 0f)
