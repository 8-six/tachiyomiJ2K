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

@Suppress("LongParameterList") // Test fixture mirrors the domain models and defaults every optional field.
internal fun entry(
    key: WorkKey,
    title: String,
    kind: MediaKind = MediaKind.MANGA,
    details: LibraryDetails = LibraryDetails(),
    chapters: List<Chapter> = emptyList(),
    id: Long? = null,
): LibraryEntry =
    LibraryEntry(
        work = Work(key = key, title = title, kind = kind, isFavorite = true),
        chapters = chapters,
        details = details,
        id = id,
    )

@Suppress("LongParameterList") // Test fixture mirrors the domain models and defaults every optional field.
internal fun chapter(
    path: String,
    kind: MediaKind = MediaKind.MANGA,
    isRead: Boolean = false,
    isBookmarked: Boolean = false,
    scanlator: String? = null,
    chapterNumber: Double? = null,
    isBlacklisted: Boolean = false,
    bookmarkColor: Int = 0,
    sourceOrder: Long = 0L,
): Chapter {
    val position =
        when (kind) {
            MediaKind.MANGA -> ReadingPosition.Page(0)
            MediaKind.NOVEL -> ReadingPosition.Text(0)
        }

    return Chapter(
        path = path,
        title = path,
        sourceOrder = sourceOrder,
        position = position,
        isRead = isRead,
        isBookmarked = isBookmarked,
        scanlator = scanlator,
        chapterNumber = chapterNumber,
        isBlacklisted = isBlacklisted,
        bookmarkColor = bookmarkColor,
    )
}
