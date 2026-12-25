package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Where the covers of merged works come from: a merged work has no source of its own to ask. */
class MergedCovers(
    private val database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    /** The source of the member whose cover is at [url], or null when no member has it. */
    suspend fun sourceOf(url: String): Long? =
        withContext(ioDispatcher) { database.libraryQueries.mergedCoverSource(url).executeAsOneOrNull() }
}
