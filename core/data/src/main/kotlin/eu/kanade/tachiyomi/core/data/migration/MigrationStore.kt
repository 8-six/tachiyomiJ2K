package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationPlan

interface MigrationStore {
    suspend fun candidates(source: WorkKey): MigrationCandidates?

    suspend fun onlineCandidates(source: WorkKey): MigrationOnlineCandidates?

    suspend fun prepareOnlineDestination(candidate: MigrationOnlineCandidate): MigrationDestinationPrepareOutcome

    suspend fun plan(
        source: WorkKey,
        destination: WorkKey,
        mode: MigrationMode,
        now: Long,
    ): MigrationPlanOutcome

    suspend fun apply(plan: MigrationPlan): Result<MigrationApplyReport>
}
