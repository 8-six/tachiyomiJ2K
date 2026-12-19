package eu.kanade.tachiyomi.core.track.anilist

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The AniList access token as J2K stores it in its track token preference. [expires] is when it
 * expires, in epoch milliseconds, and [expiresIn] its lifetime in milliseconds.
 */
@Serializable
class AnilistOAuth(
    @SerialName("access_token")
    val accessToken: String,
    @SerialName("token_type")
    val tokenType: String,
    val expires: Long,
    @SerialName("expires_in")
    val expiresIn: Long,
) {
    /** Whether the token is expired at [nowMillis], a minute early so a request never races the expiry. */
    fun isExpired(nowMillis: Long): Boolean = nowMillis > expires - EXPIRY_MARGIN_MILLIS

    /** The token is never printed. */
    override fun toString(): String = "AnilistOAuth(tokenType=$tokenType, expires=$expires)"

    companion object {
        private const val EXPIRY_MARGIN_MILLIS = 60_000L
    }
}
