package eu.kanade.tachiyomi.data.source

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga

/**
 * The works and chapters the app hands to an extension. They carry the `memo` the extension filled when it listed
 * them: some find the address of a chapter only there, and refuse to open one that comes without it.
 */
interface SourceEntries {
    suspend fun work(key: WorkKey): SManga

    /** The chapter at [chapterPath] of the work [key], with only its path when it is not stored. */
    suspend fun chapter(
        key: WorkKey,
        chapterPath: String,
    ): SChapter
}
