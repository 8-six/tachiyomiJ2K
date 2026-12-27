package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationPlanningResult

sealed interface MigrationPlanOutcome {
    data class Planned(
        val plan: MigrationPlan,
        /** The downloaded chapters a move leaves behind, unasked for or without a pair. */
        val downloadsLeft: Int = 0,
    ) : MigrationPlanOutcome

    data class Rejected(
        val reason: MigrationPlanningResult.Rejection,
    ) : MigrationPlanOutcome

    data object Missing : MigrationPlanOutcome
}
