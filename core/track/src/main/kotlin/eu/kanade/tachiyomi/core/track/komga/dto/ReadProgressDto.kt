package eu.kanade.tachiyomi.core.track.komga.dto

import kotlinx.serialization.Serializable

/** The read progress of a read list, which Komga still answers on its v1 endpoint, counted by book index. */
@Serializable
data class ReadProgressDto(
    val booksCount: Int,
    val booksReadCount: Int,
    val booksUnreadCount: Int,
    val booksInProgressCount: Int,
    val lastReadContinuousIndex: Int,
)

/** The v1 progress in v2 terms: the index is the last book read and the book count is the last number. */
fun ReadProgressDto.toV2(): ReadProgressV2Dto =
    ReadProgressV2Dto(
        booksCount = booksCount,
        booksReadCount = booksReadCount,
        booksUnreadCount = booksUnreadCount,
        booksInProgressCount = booksInProgressCount,
        lastReadContinuousNumberSort = lastReadContinuousIndex.toFloat(),
        maxNumberSort = booksCount.toFloat(),
    )
