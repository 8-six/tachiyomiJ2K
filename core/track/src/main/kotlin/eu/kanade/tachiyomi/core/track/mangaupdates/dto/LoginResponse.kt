package eu.kanade.tachiyomi.core.track.mangaupdates.dto

import kotlinx.serialization.Serializable

/** The answer of `PUT /v1/account/login`; [context] is missing when no session was opened. */
@Serializable
data class LoginResponse(
    val context: Context? = null,
)
