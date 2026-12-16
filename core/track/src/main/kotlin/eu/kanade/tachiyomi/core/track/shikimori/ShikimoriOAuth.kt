package eu.kanade.tachiyomi.core.track.shikimori

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The OAuth token of Shikimori, stored as J2K's `OAuth` JSON so a stored login carries over. */
@Serializable
internal class ShikimoriOAuth(
    @SerialName("access_token")
    val accessToken: String,
    @SerialName("token_type")
    val tokenType: String,
    @SerialName("created_at")
    val createdAt: Long,
    @SerialName("expires_in")
    val expiresIn: Long,
    @SerialName("refresh_token")
    val refreshToken: String? = null,
) {
    /** Whether the token is expired at [nowMillis], an hour early as in J2K. The access token lives one day. */
    fun isExpired(nowMillis: Long): Boolean =
        nowMillis / MILLIS_PER_SECOND > createdAt + expiresIn - EXPIRY_MARGIN_SECONDS

    /** Neither token is printed. */
    override fun toString(): String = "ShikimoriOAuth(tokenType=$tokenType, createdAt=$createdAt, expiresIn=$expiresIn)"

    companion object {
        private const val MILLIS_PER_SECOND = 1000L
        private const val EXPIRY_MARGIN_SECONDS = 3600L
    }
}
