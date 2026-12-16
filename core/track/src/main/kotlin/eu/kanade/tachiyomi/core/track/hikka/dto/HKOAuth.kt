package eu.kanade.tachiyomi.core.track.hikka.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val MILLIS_PER_SECOND = 1000L

private const val EXPIRY_MARGIN_SECONDS = 5 * 60L

/**
 * The token of Hikka, stored as J2K stored it (`track_token_10`), so the field names stay J2K's.
 * [expiration] and [created] are epoch seconds; J2K renews the token five minutes before it expires.
 */
@Serializable
internal class HKOAuth(
    @SerialName("secret") val accessToken: String,
    val expiration: Long,
    val created: Long,
) {
    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        nowMillis / MILLIS_PER_SECOND >= expiration - EXPIRY_MARGIN_SECONDS

    /** The token is never printed. */
    override fun toString(): String = "HKOAuth(expiration=$expiration, created=$created)"
}
