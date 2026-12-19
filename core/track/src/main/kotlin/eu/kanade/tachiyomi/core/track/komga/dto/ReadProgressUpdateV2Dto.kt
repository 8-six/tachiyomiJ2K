package eu.kanade.tachiyomi.core.track.komga.dto

import kotlinx.serialization.Serializable

/** The progress a series takes on the v2 endpoint: the sort number of the last book read. */
@Serializable
data class ReadProgressUpdateV2Dto(
    val lastBookNumberSortRead: Float,
)
