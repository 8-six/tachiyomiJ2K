package eu.kanade.tachiyomi.data.reader

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.download.chaptersToDownloadWhileReading

/**
 * J2K's "Download ahead": while a downloaded chapter of a library work is read and the chapter after it is downloaded
 * too, the unread chapters after that one are queued until [chaptersAhead] chapters past the open one are covered.
 * [readingOrder] is the work's reading order and [isDownloaded] says whether a chapter is downloaded or queued.
 */
internal fun downloadAheadChapters(
    readingOrder: List<Chapter>,
    openChapterPath: String,
    isFavorite: Boolean,
    chaptersAhead: Int,
    isDownloaded: (Chapter) -> Boolean,
): List<Chapter> {
    val index = readingOrder.indexOfFirst { chapter -> chapter.path == openChapterPath }
    val current = readingOrder.getOrNull(index).takeIf { index >= 0 }
    val next = readingOrder.getOrNull(index + 1).takeIf { index >= 0 }
    val upcoming = if (next == null) emptyList() else readingOrder.drop(index + 2).filterNot { it.isRead }

    return chaptersToDownloadWhileReading(
        isFavorite = isFavorite,
        chaptersAhead = chaptersAhead,
        isCurrentChapterDownloaded = current != null && isDownloaded(current),
        isNextChapterDownloaded = next != null && isDownloaded(next),
        upcomingUnreadChapters = upcoming,
    ).filterNot(isDownloaded)
}
