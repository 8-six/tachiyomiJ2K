package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.database.LibraryQueries

/** Gives the work [toId] the tracking of [fromId], only for the trackers it lacks, so it keeps its own. */
internal fun LibraryQueries.copyTracking(
    fromId: Long,
    toId: Long,
) {
    val tracked =
        trackingByWork(toId)
            .executeAsList()
            .map { track -> track.sync_id }
            .toSet()

    trackingByWork(fromId).executeAsList().filter { track -> track.sync_id !in tracked }.forEach { track ->
        insertTracking(
            work_id = toId,
            sync_id = track.sync_id,
            library_id = track.library_id,
            media_id = track.media_id,
            tracking_url = track.tracking_url,
            title = track.title,
            last_chapter_read = track.last_chapter_read,
            total_chapters = track.total_chapters,
            score = track.score,
            status = track.status,
            started_reading_date = track.started_reading_date,
            finished_reading_date = track.finished_reading_date,
            is_private = track.is_private,
        )
    }
}
