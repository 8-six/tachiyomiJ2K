package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.MARK_DUPLICATE_CHAPTER_READ_EXISTING

/** J2K's "mark duplicate read chapter as read", after reading: the unread copies of this chapter number become read. */
internal suspend fun MangaReaderServices.markDuplicatesRead(
    key: WorkKey,
    chapterPath: String,
) {
    if (MARK_DUPLICATE_CHAPTER_READ_EXISTING in preferences.markDuplicateReadChapterAsRead().get()) {
        library.markDuplicatesRead(key = key, chapterPath = chapterPath)
    }
}
