package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable

@Immutable
data class BatchMigrationReportRow(
    val title: String,
    val outcome: BatchMigrationOutcomeKind,
    val destinationTitle: String? = null,
)
