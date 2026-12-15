package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationPlanningResult

sealed interface MigrationPlanOutcome {
    data class Planned(
        val plan: MigrationPlan,
    ) : MigrationPlanOutcome

    data class Rejected(
        val reason: MigrationPlanningResult.Rejection,
    ) : MigrationPlanOutcome

    data object Missing : MigrationPlanOutcome
}
