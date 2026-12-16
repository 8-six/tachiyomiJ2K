package eu.kanade.tachiyomi.core.track.comick

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * ComicK's OAuth token, stored as J2K's JSON. [expiresIn] is its lifetime in seconds and [expiresAt] its expiry in
 * epoch seconds, if the response has that instead. [receivedAt] (epoch milliseconds) isn't part of the response: it is
 * written out with the token, or a restored token would count [expiresIn] from the moment it was restored.
 */
@Serializable
internal data class ComickOAuth(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String? = null,
    @SerialName("expires_in") val expiresIn: Long? = null,
    @SerialName("expires_at") val expiresAt: Long? = null,
    @SerialName("refresh_token") val refreshToken: String? = null,
    val scope: String = "",
    val receivedAt: Long = System.currentTimeMillis(),
) {
    /** Neither token is printed. */
    override fun toString(): String = "ComickOAuth(scope=$scope, receivedAt=$receivedAt)"
}

private const val DEFAULT_EXPIRY_SECONDS = 900L
private const val REFRESH_MARGIN_MILLIS = 60_000L
private const val MILLIS_PER_SECOND = 1000L

/** Whether the token expired, or expires within a minute, at [now]. An absolute expiry wins over a lifetime. */
internal fun ComickOAuth.isExpired(now: Long = System.currentTimeMillis()): Boolean {
    val lifetimeSeconds = expiresIn?.takeIf { it > 0 } ?: DEFAULT_EXPIRY_SECONDS
    val expiry =
        expiresAt?.takeIf { it > 0 }?.let { it * MILLIS_PER_SECOND } ?: receivedAt + lifetimeSeconds * MILLIS_PER_SECOND

    return now + REFRESH_MARGIN_MILLIS >= expiry
}
