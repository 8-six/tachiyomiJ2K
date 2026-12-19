package eu.kanade.tachiyomi.core.track.sync

import eu.kanade.tachiyomi.core.data.TrackingRecord
import eu.kanade.tachiyomi.core.track.Track

fun TrackingRecord.toTrack(): Track =
    Track(
        syncId = syncId,
        mediaId = mediaId,
        // The table has no null library id; J2K's null is stored as 0.
        libraryId = libraryId.takeIf { it != 0L },
        title = title,
        lastChapterRead = lastChapterRead,
        totalChapters = totalChapters,
        score = score,
        status = status,
        startedReadingDate = startedReadingDate,
        finishedReadingDate = finishedReadingDate,
        trackingUrl = trackingUrl,
        isPrivate = isPrivate,
    )

fun Track.toRecord(): TrackingRecord =
    TrackingRecord(
        syncId = syncId,
        libraryId = libraryId ?: 0L,
        mediaId = mediaId,
        trackingUrl = trackingUrl,
        title = title,
        lastChapterRead = lastChapterRead,
        totalChapters = totalChapters,
        score = score,
        status = status,
        startedReadingDate = startedReadingDate,
        finishedReadingDate = finishedReadingDate,
        isPrivate = isPrivate,
    )
