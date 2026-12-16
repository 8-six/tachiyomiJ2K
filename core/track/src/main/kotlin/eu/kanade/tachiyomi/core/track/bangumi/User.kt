package eu.kanade.tachiyomi.core.track.bangumi

import kotlinx.serialization.Serializable

/**
 * The logged-in user. [username] is the user id as a string until the user picks a username, and
 * works in the collection paths either way.
 */
@Serializable
data class User(
    val username: String,
    val nickname: String? = null,
)
