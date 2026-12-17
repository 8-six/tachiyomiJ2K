package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** Web addresses from the work's source; null when it has none, as for the local source or a missing extension. */
interface EntryLinks {
    suspend fun workUrl(key: WorkKey): String?

    suspend fun chapterUrl(
        key: WorkKey,
        chapter: EntryLinkChapter,
    ): String?
}
