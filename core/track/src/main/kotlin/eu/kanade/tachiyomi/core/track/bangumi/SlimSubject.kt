package eu.kanade.tachiyomi.core.track.bangumi

import kotlinx.serialization.Serializable

/** The subject inside a collection entry, with only its counts. */
@Serializable
data class SlimSubject(
    val volumes: Int? = 0,
    val eps: Int? = 0,
)
