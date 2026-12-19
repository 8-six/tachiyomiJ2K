package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsChapter
import eu.kanade.tachiyomi.core.data.recents.RecentsHistoryEntry

/** The chapter as a History row shows it; [entry] is its history, null for a chapter not read yet. */
internal fun RecentsChapter.toHistoryChapter(entry: RecentsHistoryEntry?): HistoryChapter =
    HistoryChapter(
        path = path,
        title = title,
        number = number,
        isRead = isRead,
        isBookmarked = isBookmarked,
        pagesLeft = pagesLeft,
        lastRead = entry?.lastRead ?: 0L,
        readDuration = entry?.readDuration ?: 0L,
    )

/** The chapter as an Updates row shows it. */
internal fun RecentsChapter.toUpdatesChapter(): UpdatesChapter =
    UpdatesChapter(
        path = path,
        title = title,
        number = number,
        scanlator = scanlator,
        isRead = isRead,
        isBookmarked = isBookmarked,
        dateFetch = dateFetch,
        dateUpload = dateUpload,
    )
