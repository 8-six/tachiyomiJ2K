package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.WorkKey

fun recordHistory(
    entries: List<HistoryEntry>,
    workKey: WorkKey,
    chapterPath: String,
    readAt: Long,
    sessionDurationMillis: Long,
): List<HistoryEntry> {
    require(readAt >= 0) { "readAt must be >= 0, was $readAt" }
    require(sessionDurationMillis >= 0) {
        "sessionDurationMillis must be >= 0, was $sessionDurationMillis"
    }

    val previous =
        entries.firstOrNull { entry ->
            entry.workKey == workKey && entry.chapterPath == chapterPath
        }

    val previousLastRead = previous?.lastReadAt ?: readAt
    val updated =
        HistoryEntry(
            workKey = workKey,
            chapterPath = chapterPath,
            lastReadAt = if (previousLastRead > readAt) previousLastRead else readAt,
            readDurationMillis = (previous?.readDurationMillis ?: 0L) + sessionDurationMillis,
        )

    return entries.filterNot { entry ->
        entry.workKey == workKey && entry.chapterPath == chapterPath
    } + updated
}

fun historyByRecency(entries: List<HistoryEntry>): List<HistoryEntry> =
    entries.sortedWith(
        compareByDescending<HistoryEntry> { entry -> entry.lastReadAt }
            .thenBy { entry -> entry.workKey.sourceId }
            .thenBy { entry -> entry.workKey.path }
            .thenBy { entry -> entry.chapterPath },
    )
