package eu.kanade.tachiyomi.core.track.kavita

import kotlinx.serialization.Serializable

/** The answer of `POST /api/Plugin/authenticate`: the JWT [token] for the API key. Neither secret is printed. */
@Serializable
data class AuthenticationDto(
    val username: String,
    val token: String,
    val apiKey: String,
) {
    override fun toString(): String = "AuthenticationDto(username=$username, token=<redacted>, apiKey=<redacted>)"
}
