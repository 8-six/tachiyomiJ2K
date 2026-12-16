package eu.kanade.tachiyomi.core.track.mangabaka

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The part of the user's profile the login needs: the name to show and the score steps. */
@Serializable
internal data class MangaBakaUserProfile(
    val id: String,
    @SerialName("rating_steps") val ratingSteps: Int,
    val nickname: String? = null,
    @SerialName("preferred_username") val preferredUsername: String? = null,
) {
    /** The name J2K saves: the nickname, else the preferred user name, else the id. */
    val displayName: String
        get() = nickname ?: preferredUsername ?: id
}
