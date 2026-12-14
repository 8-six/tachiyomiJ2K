package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey

internal fun workKey(
    path: String,
    sourceId: Long = 1L,
): WorkKey = WorkKey(sourceId = sourceId, path = path)

internal fun entry(
    key: WorkKey,
    title: String,
    kind: MediaKind = MediaKind.MANGA,
    details: LibraryDetails = LibraryDetails(),
    chapters: List<Chapter> = emptyList(),
): LibraryEntry =
    LibraryEntry(
        work = Work(key = key, title = title, kind = kind, isFavorite = true),
        chapters = chapters,
        details = details,
    )

internal fun chapter(
    path: String,
    kind: MediaKind = MediaKind.MANGA,
    isRead: Boolean = false,
    isBookmarked: Boolean = false,
): Chapter {
    val position =
        when (kind) {
            MediaKind.MANGA -> ReadingPosition.Page(0)
            MediaKind.NOVEL -> ReadingPosition.Text(0)
        }

    return Chapter(
        path = path,
        title = path,
        sourceOrder = 0L,
        position = position,
        isRead = isRead,
        isBookmarked = isBookmarked,
    )
}
