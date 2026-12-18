package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** What Local's files say about a work; the app asks its local source. */
fun interface EntryLocalFiles {
    /** Whether [key] is a Local work whose chapter files are all EPUB books, which J2K reads as a book or a comic. */
    suspend fun isEpub(key: WorkKey): Boolean
}
