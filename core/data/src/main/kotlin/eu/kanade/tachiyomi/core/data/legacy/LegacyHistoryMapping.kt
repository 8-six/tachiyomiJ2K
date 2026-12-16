package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.HistoryRecord

internal fun mapLegacyHistory(
    rows: List<LegacyRow>,
    accumulator: LegacyImportAccumulator,
) {
    for (row in rows) {
        val historyId = row.requireLong("history_id")
        val chapterId = row.requireLong("history_chapter_id")
        val reference = accumulator.chaptersByLegacyId[chapterId]
        val location =
            if (reference == null) {
                "history $historyId"
            } else {
                "work ${reference.work.work.key.sourceId}:${reference.work.work.key.path} history ${reference.chapterPath}"
            }

        val lastRead = row.optionalLong("history_last_read") ?: 0L
        val timeRead = row.optionalLong("history_time_read") ?: 0L
        val reason =
            when {
                reference == null -> "orphan history for missing chapter $chapterId"
                lastRead < 0 || timeRead < 0 -> "negative history value"
                reference.chapterPath in reference.work.historyPaths -> "duplicate history"
                else -> null
            }

        if (reason != null) {
            accumulator.issue(location = location, reason = reason)
        } else {
            val entry = checkNotNull(reference)

            entry.work.history +=
                HistoryRecord(
                    chapterPath = entry.chapterPath,
                    lastRead = lastRead,
                    readDuration = timeRead,
                )
            entry.work.historyPaths += entry.chapterPath
        }
    }
}
