package eu.kanade.tachiyomi.core.track

/**
 * What the library knows about a work when it is first tracked, so the new track starts where the
 * reader is. [firstReadAt] and [lastReadAt] are the earliest and latest reading times in the history,
 * 0 when there is none.
 */
data class NewTrackInfo(
    val isAllRead: Boolean,
    val lastChapterRead: Float,
    val firstReadAt: Long,
    val lastReadAt: Long,
)

/** [track] started from [info], as J2K's `updateNewTrackInfo` does. */
fun TrackService.withNewTrackInfo(
    track: Track,
    info: NewTrackInfo,
): Track {
    val dated =
        if (supportsReadingDates) {
            track.copy(
                startedReadingDate = info.firstReadAt.coerceAtLeast(minimumValue = 0L),
                finishedReadingDate = if (info.isAllRead) info.lastReadAt.coerceAtLeast(minimumValue = 0L) else 0L,
            )
        } else {
            track
        }

    val lastChapterRead = if (info.lastChapterRead == 0f && info.isAllRead) 1f else info.lastChapterRead
    val status =
        when {
            info.isAllRead -> completedStatus
            lastChapterRead == 0f -> planningStatus
            else -> dated.status
        }

    return dated.copy(lastChapterRead = lastChapterRead, status = status)
}
