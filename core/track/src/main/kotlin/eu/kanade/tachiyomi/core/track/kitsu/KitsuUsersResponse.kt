package eu.kanade.tachiyomi.core.track.kitsu

import kotlinx.serialization.Serializable

/** The users Kitsu found; with `filter[self]` only the logged in user. */
@Serializable
internal data class KitsuUsersResponse(
    val data: List<User>,
) {
    @Serializable
    data class User(
        val id: String,
    )
}
