package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

sealed interface MigrationPlanningResult {
    data class Planned(
        val plan: MigrationPlan,
    ) : MigrationPlanningResult

    data class Rejected(
        val reason: Rejection,
    ) : MigrationPlanningResult

    sealed interface Rejection {
        data class FormatMismatch(
            val sourceKind: MediaKind,
            val destinationKind: MediaKind,
        ) : Rejection

        data class SameWork(
            val key: WorkKey,
        ) : Rejection
    }
}
