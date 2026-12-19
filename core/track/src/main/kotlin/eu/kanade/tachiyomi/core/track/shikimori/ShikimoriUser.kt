package eu.kanade.tachiyomi.core.track.shikimori

import kotlinx.serialization.Serializable

/** The user of `/api/users/whoami`; J2K keeps only the id, as the user name. */
@Serializable
internal data class ShikimoriUser(
    val id: Int,
)
