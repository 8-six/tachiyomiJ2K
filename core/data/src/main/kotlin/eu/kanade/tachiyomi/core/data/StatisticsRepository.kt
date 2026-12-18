package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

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

    suspend fun getLibraryOverview(): LibraryOverview =
        withContext(ioDispatcher) {
            val row = queries.libraryStatistics().executeAsOne()

            LibraryOverview(
                works = row.works,
                localWorks = row.local_works,
                chapters = row.chapters,
                readChapters = row.read_chapters,
                trackedWorks = row.tracked_works,
                sources = row.sources,
                readDuration = row.read_duration,
            )
        }

    /** Library works by publishing status (the source's SManga status code), largest first. */
    suspend fun getStatusCounts(): List<StatisticsCount<Int>> =
        withContext(ioDispatcher) {
            queries.libraryStatusCounts().executeAsList().map { row ->
                StatisticsCount(value = row.status.toInt(), works = row.works)
            }
        }

    /** Library works by source id, largest first. */
    suspend fun getSourceCounts(): List<StatisticsCount<Long>> =
        withContext(ioDispatcher) {
            queries.librarySourceCounts().executeAsList().map { row ->
                StatisticsCount(value = row.source_id, works = row.works)
            }
        }

    /** Library works by kind (manga or novel), largest first. */
    suspend fun getKindCounts(): List<StatisticsCount<MediaKind>> =
        withContext(ioDispatcher) {
            queries.libraryKindCounts().executeAsList().map { row ->
                StatisticsCount(value = MediaKind.valueOf(row.kind), works = row.works)
            }
        }

    /** Library works by tracker, with the mean of the scores that are set. */
    suspend fun getTrackerStatistics(): List<TrackerStatistics> =
        withContext(ioDispatcher) {
            queries.libraryTrackerCounts().executeAsList().map { row ->
                val meanScore = if (row.scored > 0) row.score_sum / row.scored else null

                TrackerStatistics(syncId = row.sync_id.toInt(), works = row.works, meanScore = meanScore)
            }
        }

    /**
     * Reading per day from [since] on, in [zone]. The history keeps one row per chapter, so a chapter read on
     * several days counts on the last one, as in J2K's read duration details.
     */
    suspend fun getReadingDays(
        since: Long,
        zone: ZoneId,
    ): List<ReadingDay> =
        withContext(ioDispatcher) {
            val rowsByDay =
                queries
                    .historyReadSince(since)
                    .executeAsList()
                    .groupBy { row -> dayOf(row.last_read, zone) }

            rowsByDay.keys.sorted().map { day ->
                val rows = rowsByDay.getValue(day)

                ReadingDay(day = day, chapters = rows.size, readDuration = rows.sumOf { row -> row.read_duration })
            }
        }

    private fun dayOf(
        epochMillis: Long,
        zone: ZoneId,
    ): LocalDate = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
}
