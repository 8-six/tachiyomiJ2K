package eu.kanade.tachiyomi.core.track.mangaupdates.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The session MangaUpdates opens at login: [sessionToken] is the bearer token of the user [uid]. */
@Serializable
data class Context(
    @SerialName("session_token")
    val sessionToken: String,
    val uid: Long,
) {
    // The session token is a credential: it never reaches a log or an exception message.
    override fun toString(): String = "Context(sessionToken=<redacted>, uid=$uid)"
}
