package eu.kanade.tachiyomi.core.track.bangumi

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One entry of the user's collection, with only the fields the tracker reads. */
@Serializable
data class CollectionResponse(
    val rate: Int? = 0,
    val type: Int? = null,
    @SerialName("ep_status") val epStatus: Int? = 0,
    @SerialName("vol_status") val volStatus: Int? = 0,
    @SerialName("private") val isPrivate: Boolean = false,
    val subject: SlimSubject? = null,
)
