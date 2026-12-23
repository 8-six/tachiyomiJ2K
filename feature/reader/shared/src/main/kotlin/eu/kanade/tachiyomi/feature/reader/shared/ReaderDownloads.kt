package eu.kanade.tachiyomi.feature.reader.shared

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * J2K's download automation while reading. The app runs it outside the reader's scope, so a reader that closes right
 * after a chapter is read still removes or queues its downloads.
 */
interface ReaderDownloads {
    /** [chapterPath] of [key] was just stored as read: J2K's "Remove after read". */
    fun chapterRead(
        key: WorkKey,
        chapterPath: String,
    )

    /** [chapterPath] of [key] was just opened: J2K's "Download ahead" queues the unread chapters after it. */
    fun chapterOpened(
        key: WorkKey,
        chapterPath: String,
    ) {
        // Nothing to queue unless the app downloads ahead.
    }

    /** Which of [chapterPaths] of [key] are saved on the device, for the marks J2K's transition page shows. */
    suspend fun downloadedChapters(
        key: WorkKey,
        chapterPaths: Set<String>,
    ): Set<String> = emptySet()
}
