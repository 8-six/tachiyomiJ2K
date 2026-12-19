package eu.kanade.tachiyomi.core.data.stats

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import eu.kanade.tachiyomi.core.database.FavoriteCategories as CategoryRow
import eu.kanade.tachiyomi.core.database.FavoriteChapterCounts as CountRow
import eu.kanade.tachiyomi.core.database.History as HistoryRow
import eu.kanade.tachiyomi.core.database.Tracking as TrackingRow
import eu.kanade.tachiyomi.core.database.Work as WorkRow

/** Reads the library for J2K's detailed statistics; [StatsCalculator] groups it. */
class StatsDetailsRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries: LibraryQueries = database.libraryQueries

    /** Every library work, with the user's edited title, status and genres, as the library shows them. */
    suspend fun getWorks(): List<StatsWork> = withContext(ioDispatcher) { queries.transactionWithResult { read() } }

    /** Time read per work in `[start, end)`, longest first; a chapter counts on the day it was last read. */
    suspend fun getReadingBetween(
        start: Long,
        end: Long,
    ): List<StatsPeriodWork> =
        withContext(ioDispatcher) {
            queries.historyReadBetween(start = start, end = end).executeAsList().map { row ->
                StatsPeriodWork(
                    id = row.id,
                    title = row.title,
                    sourceId = row.source_id,
                    path = row.path,
                    readDuration = row.read_duration,
                    chapters = row.chapters.toInt(),
                )
            }
        }

    private fun read(): List<StatsWork> {
        val custom = queries.favoriteCustomInfo().executeAsList().associateBy { info -> info.work_id }
        val relations =
            Relations(
                genres = queries.favoriteGenres().executeAsList().groupBy({ it.work_id }, { it.name }),
                customGenres = queries.favoriteCustomGenres().executeAsList().groupBy({ it.work_id }, { it.name }),
                counts = queries.favoriteChapterCounts().executeAsList().associateBy { count -> count.work_id },
                history = queries.favoriteHistory().executeAsList().groupBy { history -> history.work_id },
                tracking = queries.favoriteTracking().executeAsList().groupBy { tracking -> tracking.work_id },
                categories = queries.favoriteCategories().executeAsList().groupBy { category -> category.work_id },
            )

        return queries.favoriteWorks().executeAsList().map { row ->
            val info = custom[row.id]
            val isGenresEdited = info != null && info.genres_overridden != 0L

            work(
                row = row,
                title = info?.title ?: row.title,
                status = info?.status ?: row.status,
                genres = if (isGenresEdited) relations.customGenres[row.id] else relations.genres[row.id],
                relations = relations,
            )
        }
    }

    private fun work(
        row: WorkRow,
        title: String,
        status: Long,
        genres: List<String>?,
        relations: Relations,
    ): StatsWork {
        val count = relations.counts[row.id]
        val history = relations.history[row.id].orEmpty()
        val readChapters = count?.run { read_chapters.toInt() } ?: 0

        return StatsWork(
            id = row.id,
            title = title,
            sourceId = row.source_id,
            kind = MediaKind.valueOf(row.kind),
            status = status.toInt(),
            chapters = count?.run { chapters.toInt() } ?: 0,
            readChapters = readChapters,
            readDuration = history.sumOf { entry -> entry.read_duration },
            // J2K's start year: the first chapter read, once any chapter is marked read.
            firstReadAt =
                if (readChapters > 0) {
                    history.filter { entry -> entry.last_read > 0L }.minOfOrNull { entry -> entry.last_read }
                } else {
                    null
                },
            genres = genres.orEmpty(),
            categories =
                relations.categories[row.id].orEmpty().map { category ->
                    StatsCategory(id = category.id, name = category.name)
                },
            tracks =
                relations.tracking[row.id].orEmpty().map { tracking ->
                    StatsTrack(syncId = tracking.sync_id.toInt(), score = tracking.score)
                },
        )
    }

    private data class Relations(
        val genres: Map<Long, List<String>>,
        val customGenres: Map<Long, List<String>>,
        val counts: Map<Long, CountRow>,
        val history: Map<Long, List<HistoryRow>>,
        val tracking: Map<Long, List<TrackingRow>>,
        val categories: Map<Long, List<CategoryRow>>,
    )
}
