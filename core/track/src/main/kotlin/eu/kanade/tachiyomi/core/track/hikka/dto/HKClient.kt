package eu.kanade.tachiyomi.core.track.hikka.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The OAuth client a token was issued to. */
@Serializable
internal data class HKClient(
    val reference: String,
    val name: String,
    val description: String,
    @SerialName("verified") val isVerified: Boolean,
    val user: HKUser,
    val created: Long,
    val updated: Long,
)
