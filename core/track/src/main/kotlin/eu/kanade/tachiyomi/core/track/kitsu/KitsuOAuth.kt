package eu.kanade.tachiyomi.core.track.kitsu

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The OAuth token of Kitsu, stored as J2K stored it (`track_token_3`), so the field names stay J2K's. */
@Serializable
internal data class KitsuOAuth(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("expires_in") val expiresIn: Long,
    @SerialName("refresh_token") val refreshToken: String? = null,
) {
    /** Neither token is printed. */
    override fun toString(): String = "KitsuOAuth(tokenType=$tokenType, createdAt=$createdAt, expiresIn=$expiresIn)"
}

private const val MILLIS_PER_SECOND = 1000L

// J2K refreshes the token an hour before it expires.
private const val REFRESH_MARGIN_SECONDS = 3600L

/** Whether the token expires within the hour, when J2K refreshes it. */
internal fun KitsuOAuth.isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
    nowMillis / MILLIS_PER_SECOND > createdAt + expiresIn - REFRESH_MARGIN_SECONDS
