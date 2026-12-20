package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class TrackingRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries: LibraryQueries = database.libraryQueries

    suspend fun getTracking(key: WorkKey): List<TrackingRecord> =
        withContext(ioDispatcher) {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

            if (work == null) {
                emptyList()
            } else {
                queries.trackingByWork(work.id).executeAsList().map(::mapTrackingRecord)
            }
        }

    /** The tracker entries of the library's works: media ids by tracker id. */
    suspend fun libraryMediaIds(): Map<Int, Set<Long>> =
        withContext(ioDispatcher) {
            queries
                .favoriteTracking()
                .executeAsList()
                .groupBy(keySelector = { row -> row.sync_id.toInt() }, valueTransform = { row -> row.media_id })
                .mapValues { (_, ids) -> ids.toSet() }
        }

    suspend fun getTrack(
        key: WorkKey,
        syncId: Int,
    ): TrackingRecord? =
        withContext(ioDispatcher) {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
            val track =
                work?.let {
                    queries.trackingByKey(work_id = it.id, sync_id = syncId.toLong()).executeAsOneOrNull()
                }

            track?.let(::mapTrackingRecord)
        }

    suspend fun saveTracking(
        key: WorkKey,
        record: TrackingRecord,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work == null) {
                    false
                } else {
                    val syncId = record.syncId.toLong()
                    val stored = queries.trackingByKey(work_id = work.id, sync_id = syncId).executeAsOneOrNull()

                    if (stored == null) {
                        queries.insertTracking(
                            work_id = work.id,
                            sync_id = syncId,
                            library_id = record.libraryId,
                            media_id = record.mediaId,
                            tracking_url = record.trackingUrl,
                            title = record.title,
                            last_chapter_read = record.lastChapterRead.toDouble(),
                            total_chapters = record.totalChapters.toLong(),
                            score = record.score.toDouble(),
                            status = record.status.toLong(),
                            started_reading_date = record.startedReadingDate,
                            finished_reading_date = record.finishedReadingDate,
                            is_private = record.isPrivate,
                        )
                    } else {
                        queries.updateTracking(
                            library_id = record.libraryId,
                            media_id = record.mediaId,
                            tracking_url = record.trackingUrl,
                            title = record.title,
                            last_chapter_read = record.lastChapterRead.toDouble(),
                            total_chapters = record.totalChapters.toLong(),
                            score = record.score.toDouble(),
                            status = record.status.toLong(),
                            started_reading_date = record.startedReadingDate,
                            finished_reading_date = record.finishedReadingDate,
                            is_private = record.isPrivate,
                            work_id = work.id,
                            sync_id = syncId,
                        )
                    }

                    if (work.favorite) SmartCategorySync.sync(queries = queries, workId = work.id, kind = work.kind)
                    true
                }
            }
        }

    suspend fun deleteTracking(
        key: WorkKey,
        syncId: Int,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val stored =
                    work?.let {
                        queries.trackingByKey(work_id = it.id, sync_id = syncId.toLong()).executeAsOneOrNull()
                    }

                if (work == null || stored == null) {
                    false
                } else {
                    queries.deleteTracking(work_id = work.id, sync_id = syncId.toLong())
                    true
                }
            }
        }
}
