package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.LibrarySnapshotReader
import eu.kanade.tachiyomi.core.data.TrackingRecord
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationCandidateRanker
import eu.kanade.tachiyomi.domain.migration.MigrationDestination
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationPlanner
import eu.kanade.tachiyomi.domain.migration.MigrationPlanningResult
import eu.kanade.tachiyomi.domain.migration.MigrationReadHistory
import eu.kanade.tachiyomi.domain.migration.MigrationSource
import eu.kanade.tachiyomi.domain.migration.MigrationTracking
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.sql.SQLException

class MigrationRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) : MigrationStore {
    private val libraryQueries = database.libraryQueries
    private val snapshotReader = LibrarySnapshotReader(libraryQueries)
    private val writer =
        MigrationPlanWriter(
            queries = libraryQueries,
            migrationQueries = database.migrationQueries,
        )

    override suspend fun candidates(source: WorkKey): MigrationCandidates? =
        withContext(ioDispatcher) {
            val state = snapshotReader.read()
            val sourceRecord = state.works.firstOrNull { record -> record.work.key == source }

            sourceRecord?.let { record ->
                val pool =
                    state.works
                        .filter { other -> other.work.key != record.work.key && other.work.kind == record.work.kind }
                        .map { other ->
                            MigrationCandidate(
                                key = other.work.key,
                                title = other.work.title,
                                author = other.metadata.author,
                                kind = other.work.kind,
                                chapterCount = other.chapters.size,
                            )
                        }

                val ranked =
                    MigrationCandidateRanker.rank(
                        queryTitle = record.work.title,
                        queryAuthor = record.metadata.author,
                        kind = record.work.kind,
                        candidates = pool,
                    )

                MigrationCandidates(
                    sourceTitle = record.work.title,
                    sourceKind = record.work.kind,
                    candidates = ranked,
                )
            }
        }

    override suspend fun plan(
        source: WorkKey,
        destination: WorkKey,
        mode: MigrationMode,
        now: Long,
    ): MigrationPlanOutcome =
        withContext(ioDispatcher) {
            val state = snapshotReader.read()
            val sourceRecord = state.works.firstOrNull { record -> record.work.key == source }
            val destinationRecord = state.works.firstOrNull { record -> record.work.key == destination }

            if (sourceRecord == null || destinationRecord == null) {
                MigrationPlanOutcome.Missing
            } else {
                when (
                    val result =
                        MigrationPlanner.plan(
                            source = sourceRecord.toMigrationSource(),
                            destination = destinationRecord.toMigrationDestination(),
                            mode = mode,
                            now = now,
                        )
                ) {
                    is MigrationPlanningResult.Planned -> {
                        MigrationPlanOutcome.Planned(result.plan)
                    }

                    is MigrationPlanningResult.Rejected -> {
                        MigrationPlanOutcome.Rejected(result.reason)
                    }
                }
            }
        }

    override suspend fun apply(plan: MigrationPlan): Result<MigrationApplyReport> =
        withContext(ioDispatcher) {
            try {
                val report = libraryQueries.transactionWithResult { writer.apply(plan) }

                Result.success(report)
            } catch (error: SQLException) {
                Result.failure(error)
            } catch (error: MigrationPlanRejectedException) {
                Result.failure(error)
            }
        }

    private fun WorkRecord.toMigrationSource(): MigrationSource =
        MigrationSource(
            work = work,
            author = metadata.author,
            dateAdded = metadata.dateAdded,
            chapters = chapters,
            categories = categoryKeys.filter { it.kind == work.kind }.map { it.name },
            history = history.map { it.toMigrationReadHistory() },
            tracking = tracking.map { it.toMigrationTracking() },
        )

    private fun WorkRecord.toMigrationDestination(): MigrationDestination =
        MigrationDestination(
            candidate =
                MigrationCandidate(
                    key = work.key,
                    title = work.title,
                    author = metadata.author,
                    kind = work.kind,
                    chapterCount = chapters.size,
                ),
            chapters = chapters,
            history = history.map { it.toMigrationReadHistory() },
            tracking = tracking.map { it.toMigrationTracking() },
        )

    private fun HistoryRecord.toMigrationReadHistory(): MigrationReadHistory =
        MigrationReadHistory(
            chapterPath = chapterPath,
            lastRead = lastRead,
            readDuration = readDuration,
        )

    private fun TrackingRecord.toMigrationTracking(): MigrationTracking =
        MigrationTracking(
            syncId = syncId,
            libraryId = libraryId,
            mediaId = mediaId,
            trackingUrl = trackingUrl,
            title = title,
            lastChapterRead = lastChapterRead,
            totalChapters = totalChapters,
            score = score,
            status = status,
            startedReadingDate = startedReadingDate,
            finishedReadingDate = finishedReadingDate,
            isPrivate = isPrivate,
        )
}
