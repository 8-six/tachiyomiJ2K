package eu.kanade.tachiyomi.core.track.komga.dto

import kotlinx.serialization.Serializable

/** The read progress of a series on Komga's v2 endpoint, counted by the books' sort numbers. */
@Serializable
data class ReadProgressV2Dto(
    val booksCount: Int,
    val booksReadCount: Int,
    val booksUnreadCount: Int,
    val booksInProgressCount: Int,
    val lastReadContinuousNumberSort: Float,
    val maxNumberSort: Float,
)
