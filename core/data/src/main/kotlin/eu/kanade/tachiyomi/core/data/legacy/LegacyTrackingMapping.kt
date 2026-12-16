package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.TrackingRecord

internal fun mapLegacyTracking(
    rows: List<LegacyRow>,
    accumulator: LegacyImportAccumulator,
) {
    for (row in rows) {
        val legacyId = row.requireLong("_id")
        val mangaId = row.requireLong("manga_id")
        val work = accumulator.worksByLegacyId[mangaId]
        val syncId = row.requireInt("sync_id")
        val location =
            if (work == null) {
                "manga_sync $legacyId"
            } else {
                "work ${work.work.key.sourceId}:${work.work.key.path} track $syncId"
            }

        val mediaId = row.requireLong("remote_id")
        val libraryId = row.optionalLong("library_id") ?: 0L
        val title = row.requireText("title")
        val lastChapterRead = row.requireDouble("last_chapter_read")
        val totalChapters = row.requireInt("total_chapters")
        val status = row.requireInt("status")
        val score = row.requireDouble("score")
        val trackingUrl = row.requireText("remote_url")
        val startedReadingDate = row.requireLong("start_date")
        val finishedReadingDate = row.requireLong("finish_date")
        val isPrivate = row.requireBoolean("private")
        val reason =
            when {
                work == null -> "orphan tracking for missing work $mangaId"
                syncId <= 0 -> "invalid tracking service $syncId"
                !lastChapterRead.isFinite() || lastChapterRead < 0 -> "invalid tracking last chapter read"
                totalChapters < 0 -> "negative tracking total chapters"
                !score.isFinite() -> "invalid tracking score"
                syncId in work.trackingSyncIds -> "duplicate tracking service"
                else -> null
            }

        if (reason != null) {
            accumulator.issue(location = location, reason = reason)
        } else {
            val entry = checkNotNull(work)

            entry.tracking +=
                TrackingRecord(
                    syncId = syncId,
                    libraryId = libraryId,
                    mediaId = mediaId,
                    trackingUrl = trackingUrl,
                    title = title,
                    lastChapterRead = lastChapterRead.toFloat(),
                    totalChapters = totalChapters,
                    score = score.toFloat(),
                    status = status,
                    startedReadingDate = startedReadingDate,
                    finishedReadingDate = finishedReadingDate,
                    isPrivate = isPrivate,
                )
            entry.trackingSyncIds += syncId
        }
    }
}
