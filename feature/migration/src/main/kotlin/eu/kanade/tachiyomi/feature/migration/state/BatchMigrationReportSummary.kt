package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable

@Immutable
data class BatchMigrationReportSummary(
    val migrated: Int,
    val skipped: Int,
    val failed: Int,
    val totals: MigrationApplySummary,
    val rows: List<BatchMigrationReportRow>,
)
