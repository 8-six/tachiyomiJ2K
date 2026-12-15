package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.LibrarySnapshotReader
import eu.kanade.tachiyomi.core.data.TrackingRecord
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationCandidateRanker
import eu.kanade.tachiyomi.domain.migration.MigrationCustomInfo
import eu.kanade.tachiyomi.domain.migration.MigrationDestination
import eu.kanade.tachiyomi.domain.migration.MigrationEnhancedTracker
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSource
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
    private val onlineSource: MigrationOnlineSource? = null,
    private val downloadRelocator: MigrationDownloadRelocator? = null,
    private val enhancedTrackers: List<MigrationEnhancedTracker> = emptyList(),
) : MigrationStore {
    private val libraryQueries = database.libraryQueries
    private val snapshotReader = LibrarySnapshotReader(libraryQueries)
    private val writer =
        MigrationPlanWriter(
            queries = libraryQueries,
            migrationQueries = database.migrationQueries,
        )
    private val importer = MigrationDestinationImporter(libraryQueries)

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

    override suspend fun onlineCandidates(source: WorkKey): MigrationOnlineCandidates? {
        val snapshot = withContext(ioDispatcher) { snapshotReader.read() }
        val record = snapshot.works.firstOrNull { other -> other.work.key == source } ?: return null
        val gateway = onlineSource

        return if (gateway == null) {
            MigrationOnlineCandidates(
                sourceTitle = record.work.title,
                sourceKind = record.work.kind,
                candidates = emptyList(),
                failedSources = 0,
            )
        } else {
            val found =
                gateway.search(
                    title = record.work.title,
                    author = record.metadata.author,
                    kind = record.work.kind,
                    excludedSourceId = source.sourceId,
                )
            val byKey = found.candidates.associateBy { candidate -> candidate.key }
            val existingKeys = snapshot.works.mapTo(mutableSetOf()) { other -> other.work.key }
            val pool =
                found.candidates.map { candidate ->
                    MigrationCandidate(
                        key = candidate.key,
                        title = candidate.title,
                        author = candidate.author,
                        kind = candidate.kind,
                        chapterCount = 0,
                    )
                }

            val matched = mutableListOf<ScoredMigrationOnlineCandidate>()
            val scoredCandidates =
                MigrationCandidateRanker.rank(
                    queryTitle = record.work.title,
                    queryAuthor = record.metadata.author,
                    kind = record.work.kind,
                    candidates = pool,
                )

            for (scored in scoredCandidates) {
                val key = scored.candidate.key
                val isAllowed = key != source && key !in existingKeys
                val candidate = if (isAllowed) byKey[key] else null

                if (candidate != null) {
                    matched += ScoredMigrationOnlineCandidate(candidate = candidate, score = scored.score)
                }
            }

            val ranked = matched.take(MAX_ONLINE_CANDIDATES)

            MigrationOnlineCandidates(
                sourceTitle = record.work.title,
                sourceKind = record.work.kind,
                candidates = ranked,
                failedSources = found.failedSources,
            )
        }
    }

    override suspend fun prepareOnlineDestination(
        candidate: MigrationOnlineCandidate,
    ): MigrationDestinationPrepareOutcome {
        val destination = onlineSource?.fetch(candidate)

        if (destination == null) return MigrationDestinationPrepareOutcome.Failed

        return try {
            withContext(ioDispatcher) {
                libraryQueries.transactionWithResult {
                    if (importer.import(candidate = candidate, destination = destination)) {
                        MigrationDestinationPrepareOutcome.Ready
                    } else {
                        MigrationDestinationPrepareOutcome.Failed
                    }
                }
            }
        } catch (_: SQLException) {
            MigrationDestinationPrepareOutcome.Failed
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
                val downloadedChapterPaths = downloadRelocator?.downloadedChapterPaths(source).orEmpty()

                when (
                    val result =
                        MigrationPlanner.plan(
                            source = sourceRecord.toMigrationSource(downloadedChapterPaths),
                            destination = destinationRecord.toMigrationDestination(),
                            mode = mode,
                            now = now,
                            enhancedTrackers = enhancedTrackers,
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
                val relocation =
                    if (plan.downloads.isEmpty()) {
                        MigrationDownloadRelocation()
                    } else {
                        downloadRelocator?.relocate(plan) ?: MigrationDownloadRelocation()
                    }

                Result.success(report.copy(downloadRelocation = relocation))
            } catch (error: SQLException) {
                Result.failure(error)
            } catch (error: MigrationPlanRejectedException) {
                Result.failure(error)
            }
        }

    private fun WorkRecord.toMigrationSource(downloadedChapterPaths: Set<String>): MigrationSource =
        MigrationSource(
            work = work,
            author = metadata.author,
            dateAdded = metadata.dateAdded,
            chapters = chapters,
            categories = categoryKeys.filter { it.kind == work.kind }.map { it.name },
            history = history.map { it.toMigrationReadHistory() },
            tracking = tracking.map { it.toMigrationTracking() },
            downloadedChapterPaths = downloadedChapterPaths,
            customInfo = customInfo?.takeIf { it.hasMetadataOverrides }?.toMigrationCustomInfo(),
            hasCustomCover = customInfo?.hasCover == true,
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

    private fun WorkCustomInfo.toMigrationCustomInfo(): MigrationCustomInfo =
        MigrationCustomInfo(
            title = title,
            author = author,
            artist = artist,
            description = description,
            genres = genres,
            status = status,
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

    private companion object {
        const val MAX_ONLINE_CANDIDATES = 30
    }
}
