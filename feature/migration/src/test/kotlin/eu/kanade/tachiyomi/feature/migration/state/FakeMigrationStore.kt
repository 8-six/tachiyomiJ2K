package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.data.migration.MigrationApplyReport
import eu.kanade.tachiyomi.core.data.migration.MigrationAutoMatch
import eu.kanade.tachiyomi.core.data.migration.MigrationCandidates
import eu.kanade.tachiyomi.core.data.migration.MigrationDestinationPrepareOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationLibraryWork
import eu.kanade.tachiyomi.core.data.migration.MigrationOnlineCandidates
import eu.kanade.tachiyomi.core.data.migration.MigrationPlanOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationSearchOptions
import eu.kanade.tachiyomi.core.data.migration.MigrationStore
import eu.kanade.tachiyomi.core.data.migration.MigrationWorkSummary
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationFlags
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationSourceOption
import kotlinx.coroutines.yield

internal class FakeMigrationStore(
    var candidatesResult: MigrationCandidates? = null,
    var planOutcome: MigrationPlanOutcome = MigrationPlanOutcome.Missing,
    var applyResult: Result<MigrationApplyReport> = Result.failure(IllegalStateException("not set")),
    var onlineResult: MigrationOnlineCandidates? =
        MigrationOnlineCandidates(
            sourceTitle = "Obra",
            sourceKind = MediaKind.MANGA,
            candidates = emptyList(),
            failedSources = 0,
        ),
    var prepareOutcome: MigrationDestinationPrepareOutcome = MigrationDestinationPrepareOutcome.Ready,
) : MigrationStore {
    val requests = mutableListOf<PlanRequest>()
    val prepared = mutableListOf<MigrationOnlineCandidate>()
    val searches = mutableListOf<MigrationSearchOptions>()
    val matchRequests = mutableListOf<WorkKey>()
    val sourceOptions = mutableListOf<MigrationSourceOption>()
    val summaries = mutableMapOf<WorkKey, MigrationWorkSummary>()
    val library = mutableListOf<MigrationLibraryWork>()
    val matches = mutableMapOf<WorkKey, MigrationAutoMatch>()
    val plans = mutableMapOf<WorkKey, MigrationPlanOutcome>()
    val appliedPlans = mutableListOf<MigrationPlan>()
    var applied: MigrationPlan? = null

    override suspend fun candidates(source: WorkKey): MigrationCandidates? = candidatesResult

    override suspend fun onlineCandidates(
        source: WorkKey,
        options: MigrationSearchOptions,
    ): MigrationOnlineCandidates? {
        searches += options

        return onlineResult
    }

    override fun sources(kind: MediaKind): List<MigrationSourceOption> = sourceOptions

    override suspend fun describe(work: WorkKey): MigrationWorkSummary? = summaries[work]

    override suspend fun libraryWorks(): List<MigrationLibraryWork> = library.toList()

    override suspend fun autoMatch(
        source: WorkKey,
        options: MigrationSearchOptions,
    ): MigrationAutoMatch {
        matchRequests += source

        return matches[source] ?: MigrationAutoMatch.Missing
    }

    override suspend fun prepareOnlineDestination(
        candidate: MigrationOnlineCandidate,
    ): MigrationDestinationPrepareOutcome {
        prepared += candidate

        return prepareOutcome
    }

    override suspend fun plan(
        source: WorkKey,
        destination: WorkKey,
        mode: MigrationMode,
        now: Long,
        flags: MigrationFlags,
    ): MigrationPlanOutcome {
        requests += PlanRequest(source = source, destination = destination, mode = mode, now = now, flags = flags)

        return plans[source] ?: planOutcome
    }

    override suspend fun apply(plan: MigrationPlan): Result<MigrationApplyReport> {
        yield()
        applied = plan
        appliedPlans += plan

        return applyResult
    }
}
