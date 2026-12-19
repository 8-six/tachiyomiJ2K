package eu.kanade.tachiyomi.core.track.mangabaka

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The OAuth token of MangaBaka, stored as J2K stored it (`track_token_11`), so the field names stay
 * MangaBaka's. [expiresAt] is in epoch seconds.
 */
@Serializable
internal class MangaBakaOAuth(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("expires_in") val expiresIn: Long,
    @SerialName("expires_at") val expiresAt: Long,
    @SerialName("token_type") val tokenType: String,
    val scope: String,
) {
    /** Whether the token expires within the next minute, as J2K checks it. */
    fun isExpired(nowSeconds: Long): Boolean = nowSeconds + EXPIRY_MARGIN_SECONDS > expiresAt

    /** Neither token is printed. */
    override fun toString(): String =
        "MangaBakaOAuth(tokenType=$tokenType, expiresIn=$expiresIn, expiresAt=$expiresAt, scope=$scope)"

    companion object {
        // J2K's safety margin.
        private const val EXPIRY_MARGIN_SECONDS = 60L
    }
}
