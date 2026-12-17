package eu.kanade.tachiyomi.core.track.komga.dto

import kotlinx.serialization.Serializable

/** The progress a read list takes on the v1 endpoint: the index of the last book read. */
@Serializable
data class ReadProgressUpdateDto(
    val lastBookRead: Int,
)
