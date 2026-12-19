package eu.kanade.tachiyomi.core.track.myanimelist

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The OAuth token of MyAnimeList, stored as J2K's JSON. [createdAt] is when it was received, in
 * epoch milliseconds, and [expiresIn] its lifetime in seconds.
 */
@Serializable
internal class MyAnimeListOAuth(
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String,
    @SerialName("created_at") val createdAt: Long = System.currentTimeMillis(),
    @SerialName("expires_in") val expiresIn: Long,
) {
    fun isExpired(): Boolean = System.currentTimeMillis() > createdAt + expiresIn * MILLIS_PER_SECOND

    /** Neither token is printed. */
    override fun toString(): String =
        "MyAnimeListOAuth(tokenType=$tokenType, createdAt=$createdAt, expiresIn=$expiresIn)"

    companion object {
        private const val MILLIS_PER_SECOND = 1000L
    }
}
