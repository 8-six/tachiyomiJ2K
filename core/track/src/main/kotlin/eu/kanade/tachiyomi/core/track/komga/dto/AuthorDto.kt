package eu.kanade.tachiyomi.core.track.komga.dto

import kotlinx.serialization.Serializable

@Serializable
data class AuthorDto(
    val name: String,
    val role: String,
)
