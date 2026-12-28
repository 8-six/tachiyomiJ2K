package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsChapter
import eu.kanade.tachiyomi.core.data.recents.RecentsHistoryEntry
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

internal fun RecentsChapter.toHistoryChapter(
    entry: RecentsHistoryEntry,
    zone: ZoneId,
): HistoryChapter =
    HistoryChapter(
        path = path,
        title = title,
        number = number,
        isRead = isRead,
        position = entry.position,
        pagesLeft = pagesLeft,
        readAt = LocalDateTime.ofInstant(Instant.ofEpochMilli(entry.lastRead), zone),
        lastRead = entry.lastRead,
        readDuration = entry.readDuration,
    )
