package eu.kanade.tachiyomi.core.track.comick

import kotlinx.serialization.Serializable

/** The public profile of the connected user, from `/me`. */
@Serializable
internal data class ComickUser(
    val id: String,
    val username: String? = null,
)
