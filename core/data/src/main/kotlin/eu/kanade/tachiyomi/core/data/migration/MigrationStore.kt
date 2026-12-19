package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationFlags
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationSourceOption

interface MigrationStore {
    suspend fun candidates(source: WorkKey): MigrationCandidates?

    suspend fun onlineCandidates(
        source: WorkKey,
        options: MigrationSearchOptions = MigrationSearchOptions(),
    ): MigrationOnlineCandidates?

    /** The installed sources of [kind] a migration can target. */
    fun sources(kind: MediaKind): List<MigrationSourceOption> = emptyList()

    suspend fun describe(work: WorkKey): MigrationWorkSummary? = null

    /** The library works a migration can start from: every favorite outside the local and merged sources. */
    suspend fun libraryWorks(): List<MigrationLibraryWork> = emptyList()

    suspend fun autoMatch(
        source: WorkKey,
        options: MigrationSearchOptions,
    ): MigrationAutoMatch = MigrationAutoMatch.Missing

    suspend fun prepareOnlineDestination(candidate: MigrationOnlineCandidate): MigrationDestinationPrepareOutcome

    suspend fun plan(
        source: WorkKey,
        destination: WorkKey,
        mode: MigrationMode,
        now: Long,
        flags: MigrationFlags = MigrationFlags(),
    ): MigrationPlanOutcome

    suspend fun apply(plan: MigrationPlan): Result<MigrationApplyReport>
}
