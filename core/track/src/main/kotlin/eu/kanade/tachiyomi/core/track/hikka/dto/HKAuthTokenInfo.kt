package eu.kanade.tachiyomi.core.track.hikka.dto

import kotlinx.serialization.Serializable

/** What Hikka knows about the current token; [created] and [expiration] are epoch seconds. */
@Serializable
internal data class HKAuthTokenInfo(
    val reference: String,
    val created: Long,
    val client: HKClient,
    val scope: List<String>,
    val expiration: Long,
    val used: Long,
)
