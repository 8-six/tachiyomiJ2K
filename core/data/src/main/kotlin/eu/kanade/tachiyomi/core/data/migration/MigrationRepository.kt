package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.data.LibrarySnapshotReader
import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationCandidateRanker
import eu.kanade.tachiyomi.domain.migration.MigrationEnhancedTracker
import eu.kanade.tachiyomi.domain.migration.MigrationFlags
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineDestination
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSearchRequest
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSource
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationPlanner
import eu.kanade.tachiyomi.domain.migration.MigrationPlanningResult
import eu.kanade.tachiyomi.domain.migration.MigrationSourceOption
import eu.kanade.tachiyomi.domain.migration.restrictedTo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.sql.SQLException

class MigrationRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
    private val onlineSource: MigrationOnlineSource? = null,
    private val downloadRelocator: MigrationDownloadRelocator? = null,
    private val enhancedTrackers: List<MigrationEnhancedTracker> = emptyList(),
    private val sources: MigrationSourceFacts = MigrationSourceFacts(),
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
                                coverUrl = other.metadata.thumbnailUrl,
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

    override fun sources(kind: MediaKind): List<MigrationSourceOption> = onlineSource?.sources(kind).orEmpty()

    override suspend fun describe(work: WorkKey): MigrationWorkSummary? {
        val record = withContext(ioDispatcher) { snapshotReader.read() }.works.firstOrNull { it.work.key == work }

        return record?.let { found ->
            val option = sources(found.work.kind).firstOrNull { source -> source.id == work.sourceId }

            MigrationWorkSummary(
                key = found.work.key,
                title = found.work.title,
                author = found.metadata.author,
                kind = found.work.kind,
                chapterCount = found.chapters.size,
                sourceName = option?.name ?: sources.names.name(work.sourceId),
                sourceLanguage = option?.language.orEmpty(),
                coverUrl = found.metadata.thumbnailUrl,
                lastChapterDate = found.chapters.maxOfOrNull { chapter -> chapter.dateUpload } ?: 0,
                readCount = found.chapters.count { chapter -> chapter.isRead },
            )
        }
    }

    override suspend fun libraryWorks(): List<MigrationLibraryWork> {
        val rows =
            withContext(ioDispatcher) {
                libraryQueries.works().executeAsList().filter { row ->
                    row.favorite && row.source_id != LOCAL_SOURCE_ID && row.source_id != MERGED_SOURCE_ID
                }
            }

        val installed =
            MediaKind.entries.associateWith { kind -> sources(kind).associateBy(MigrationSourceOption::id) }

        val obsolete = sources.obsoleteIds()

        sources.names.remember(installed.values.flatMap { found -> found.values }.associate { it.id to it.name })

        return rows.map { row ->
            val kind = MediaKind.valueOf(row.kind)
            val source = installed[kind]?.get(row.source_id)

            MigrationLibraryWork(
                key = WorkKey(sourceId = row.source_id, path = row.path),
                title = row.title,
                kind = kind,
                sourceName = source?.name,
                sourceLanguage = source?.language.orEmpty(),
                coverUrl = row.thumbnail_url,
                isSourceObsolete = source != null && row.source_id in obsolete,
                savedSourceName = if (source == null) sources.names.name(row.source_id) else null,
            )
        }
    }

    override suspend fun autoMatch(
        source: WorkKey,
        options: MigrationSearchOptions,
    ): MigrationAutoMatch {
        val gateway = onlineSource
        val work = describe(source)

        return when {
            work == null -> MigrationAutoMatch.Missing
            gateway == null -> MigrationAutoMatch.NotFound(alternatives = emptyList(), failedSources = 0)
            else -> MigrationAutoMatcher(onlineSource = gateway, import = ::importDestination).match(work, options)
        }
    }

    override suspend fun onlineCandidates(
        source: WorkKey,
        options: MigrationSearchOptions,
    ): MigrationOnlineCandidates? {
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
            val query = options.query?.run { trim().ifEmpty { null } } ?: record.work.title
            val found =
                gateway.search(
                    MigrationOnlineSearchRequest(
                        query = query,
                        author = record.metadata.author,
                        kind = record.work.kind,
                        excludedSourceId = source.sourceId,
                        sourceIds = options.sourceIds,
                    ),
                )
            val byKey = found.candidates.associateBy { candidate -> candidate.key }
            // J2K lists every result here: the user judges the title, and a work seen in Browse is still a target.
            val scoredCandidates =
                MigrationCandidateRanker.rank(
                    queryTitle = query,
                    queryAuthor = record.metadata.author,
                    kind = record.work.kind,
                    candidates = found.candidates.map(MigrationOnlineCandidate::toCandidate),
                    minTitleScore = 0.0,
                )

            val matched =
                scoredCandidates.mapNotNull { scored ->
                    val key = scored.candidate.key

                    byKey[key]
                        ?.takeIf { key != source }
                        ?.let { candidate ->
                            ScoredMigrationOnlineCandidate(candidate = candidate, score = scored.score)
                        }
                }

            // J2K puts the work's own source first; the sort keeps the ranking inside each half.
            val ownFirst = matched.sortedByDescending { scored -> scored.candidate.key.sourceId == source.sourceId }
            val ranked = ownFirst.take(MAX_ONLINE_CANDIDATES)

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
        val isImported = destination != null && importDestination(candidate = candidate, destination = destination)

        return if (isImported) MigrationDestinationPrepareOutcome.Ready else MigrationDestinationPrepareOutcome.Failed
    }

    private suspend fun importDestination(
        candidate: MigrationOnlineCandidate,
        destination: MigrationOnlineDestination,
    ): Boolean =
        try {
            withContext(ioDispatcher) {
                libraryQueries.transactionWithResult {
                    importer.import(candidate = candidate, destination = destination)
                }
            }
        } catch (_: SQLException) {
            false
        }

    override suspend fun plan(
        source: WorkKey,
        destination: WorkKey,
        mode: MigrationMode,
        now: Long,
        flags: MigrationFlags,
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
                        val plan = result.plan.restrictedTo(flags)
                        val left = downloadedChapterPaths.size - plan.downloads.size

                        MigrationPlanOutcome.Planned(
                            plan = plan,
                            downloadsLeft = if (mode == MigrationMode.MOVE) left else 0,
                        )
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

                val remaining =
                    if (plan.mode == MigrationMode.MOVE) downloadRelocator?.remaining(plan.source.key) else null

                Result.success(
                    report.copy(
                        downloadRelocation = relocation,
                        remainingDownloads = remaining ?: MigrationRemainingDownloads(),
                    ),
                )
            } catch (error: SQLException) {
                Result.failure(error)
            } catch (error: MigrationPlanRejectedException) {
                Result.failure(error)
            }
        }

    private companion object {
        const val MAX_ONLINE_CANDIDATES = 30

        // Local works are files on the device and have nowhere to move from, as in J2K's list.
        const val LOCAL_SOURCE_ID = 0L
    }
}
