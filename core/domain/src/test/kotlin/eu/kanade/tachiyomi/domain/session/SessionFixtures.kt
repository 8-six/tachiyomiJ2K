package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey

internal fun sessionChapter(
    path: String,
    kind: MediaKind,
    sourceOrder: Long = 0L,
    positionIndex: Long = 0L,
    isRead: Boolean = false,
): Chapter =
    Chapter(
        path = path,
        title = path,
        sourceOrder = sourceOrder,
        position = positionFor(kind = kind, index = positionIndex),
        isRead = isRead,
        isBookmarked = false,
    )

internal fun positionFor(
    kind: MediaKind,
    index: Long,
): ReadingPosition =
    when (kind) {
        MediaKind.MANGA -> ReadingPosition.Page(index = index)
        MediaKind.NOVEL -> ReadingPosition.Text(index = index)
    }

internal fun progressSnapshot(
    chapterPath: String,
    kind: MediaKind,
    index: Long,
    isRead: Boolean = false,
): ProgressSnapshot =
    ProgressSnapshot(
        chapterPath = chapterPath,
        position = positionFor(kind = kind, index = index),
        isRead = isRead,
    )

internal fun oppositeKind(kind: MediaKind): MediaKind =
    when (kind) {
        MediaKind.MANGA -> MediaKind.NOVEL
        MediaKind.NOVEL -> MediaKind.MANGA
    }

internal fun testWorkKey(
    sourceId: Long = 1L,
    path: String = "/work",
): WorkKey = WorkKey(sourceId = sourceId, path = path)
