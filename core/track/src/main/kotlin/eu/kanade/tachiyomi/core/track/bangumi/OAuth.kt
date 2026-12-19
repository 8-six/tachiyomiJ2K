package eu.kanade.tachiyomi.core.track.bangumi

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The token Bangumi issues. Stored as J2K stored it, so the serial names stay J2K's.
 *
 * [createdAt] is in seconds; the token counts as expired an hour before Bangumi expires it.
 */
@Serializable
data class OAuth(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String,
    @SerialName("created_at") val createdAt: Long = System.currentTimeMillis() / MILLIS_PER_SECOND,
    @SerialName("expires_in") val expiresIn: Long,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("user_id") val userId: Long? = null,
) {
    /** Neither token is printed. */
    override fun toString(): String = "OAuth(tokenType=$tokenType, createdAt=$createdAt, expiresIn=$expiresIn)"

    companion object {
        const val MILLIS_PER_SECOND = 1000L
    }
}
