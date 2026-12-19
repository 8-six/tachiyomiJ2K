package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.domain.migration.MigrationFlags
import eu.kanade.tachiyomi.domain.migration.MigrationMode

/**
 * Applies a batch one work at a time, each in its own transaction, so one failing work is reported and the others
 * still move. Each plan is built again with the final mode and boxes, because the list may wait a long time.
 */
class MigrationBatchRunner(
    private val store: MigrationStore,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun apply(
        selections: List<MigrationBatchSelection>,
        mode: MigrationMode,
        flags: MigrationFlags,
        onProgress: (done: Int) -> Unit = {},
    ): MigrationBatchReport {
        val results = mutableListOf<MigrationBatchResult>()

        for ((index, selection) in selections.withIndex()) {
            results += MigrationBatchResult(source = selection.source, outcome = applyOne(selection, mode, flags))
            onProgress(index + 1)
        }

        return MigrationBatchReport(results)
    }

    private suspend fun applyOne(
        selection: MigrationBatchSelection,
        mode: MigrationMode,
        flags: MigrationFlags,
    ): MigrationBatchOutcome {
        val destination = selection.destination ?: return MigrationBatchOutcome.Skipped
        val outcome =
            store.plan(
                source = selection.source,
                destination = destination,
                mode = mode,
                now = clock(),
                flags = flags,
            )

        return when (outcome) {
            is MigrationPlanOutcome.Planned -> applyPlan(outcome)
            is MigrationPlanOutcome.Rejected -> MigrationBatchOutcome.Failed(MigrationBatchFailure.REJECTED)
            MigrationPlanOutcome.Missing -> MigrationBatchOutcome.Failed(MigrationBatchFailure.MISSING)
        }
    }

    private suspend fun applyPlan(outcome: MigrationPlanOutcome.Planned): MigrationBatchOutcome =
        store.apply(outcome.plan).fold(
            onSuccess = { report -> MigrationBatchOutcome.Migrated(report) },
            onFailure = { _ -> MigrationBatchOutcome.Failed(MigrationBatchFailure.APPLY_FAILED) },
        )
}
