package eu.kanade.tachiyomi.core.data.migration

/** The final report of a batch: one result per work, in the batch order, and the totals the report screen shows. */
data class MigrationBatchReport(
    val results: List<MigrationBatchResult>,
) {
    private val reports: List<MigrationApplyReport>
        get() = results.mapNotNull { result -> (result.outcome as? MigrationBatchOutcome.Migrated)?.report }

    val migrated: Int
        get() = reports.size

    val skipped: Int
        get() = results.count { result -> result.outcome == MigrationBatchOutcome.Skipped }

    val failed: Int
        get() = results.count { result -> result.outcome is MigrationBatchOutcome.Failed }

    val writtenChapters: Int
        get() = reports.sumOf { report -> report.writtenChapters }

    val writtenHistoryEntries: Int
        get() = reports.sumOf { report -> report.writtenHistoryEntries }

    val linkedCategories: Int
        get() = reports.sumOf { report -> report.linkedCategories }

    val writtenTracking: Int
        get() = reports.sumOf { report -> report.writtenTracking }

    val downloadsReassociated: Int
        get() = reports.sumOf { report -> report.downloadRelocation.reassociatedOrExisting }

    val downloadsFailed: Int
        get() = reports.sumOf { report -> report.downloadRelocation.failed }
}
