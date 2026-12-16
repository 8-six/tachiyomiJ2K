package eu.kanade.tachiyomi.core.track.shikimori

import kotlinx.serialization.Serializable

/** An entry of `/api/v2/user_rates`: one work in the user's list. */
@Serializable
internal data class ShikimoriUserRate(
    val id: Long,
    val chapters: Float = 0f,
    val score: Int = 0,
    val status: String,
)
