package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class StatisticsRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries: LibraryQueries = database.libraryQueries

    suspend fun getStatistics(): LibraryStatistics =
        withContext(ioDispatcher) {
            val row = queries.statistics().executeAsOne()

            LibraryStatistics(
                works = row.works,
                libraryWorks = row.library_works,
                categories = row.categories,
                chapters = row.chapters,
                readChapters = row.read_chapters,
                bookmarkedChapters = row.bookmarked_chapters,
                historyEntries = row.history_entries,
                readDuration = row.read_duration,
                trackedWorks = row.tracked_works,
                highlights = row.highlights,
                mergedWorks = row.merged_works,
            )
        }
}
