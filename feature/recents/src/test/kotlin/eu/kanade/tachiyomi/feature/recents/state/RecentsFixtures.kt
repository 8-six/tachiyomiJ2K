package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsChapter
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

internal fun recentsWork(
    id: Long,
    title: String,
    kind: MediaKind = MediaKind.MANGA,
): RecentsWork =
    RecentsWork(
        id = id,
        key = WorkKey(sourceId = 1L, path = "/$id"),
        title = title,
        kind = kind,
        coverUrl = null,
        isFavorite = true,
    )

internal fun recentsChapter(
    path: String,
    isRead: Boolean = false,
    sourceOrder: Long = 0L,
    dateFetch: Long = 0L,
    dateUpload: Long = 0L,
): RecentsChapter =
    RecentsChapter(
        path = path,
        title = "Chapter $path",
        number = null,
        sourceOrder = sourceOrder,
        isRead = isRead,
        isBookmarked = false,
        scanlator = null,
        dateFetch = dateFetch,
        dateUpload = dateUpload,
        pagesLeft = 0L,
    )

/** Chapters [numbers], as the source lists them: the newest first. */
internal fun itemChapters(
    numbers: IntRange,
    isRead: Boolean = false,
): List<RecentsItemChapter> =
    numbers.reversed().map { number ->
        RecentsItemChapter(
            path = "/$number",
            title = "Chapter $number",
            number = number.toDouble(),
            scanlator = null,
            isRead = isRead,
        )
    }
