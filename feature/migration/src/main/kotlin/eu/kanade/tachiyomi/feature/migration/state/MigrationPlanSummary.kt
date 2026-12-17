package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable

@Immutable
data class MigrationPlanSummary(
    val destinationTitle: String,
    val chapters: Int,
    val history: Int,
    val categories: List<String>,
    val tracking: Int,
    val downloads: Int,
    val unmatchedChapters: Int,
    val conflicts: List<MigrationConflictRow>,
    val unmatchedTitles: List<String> = emptyList(),
)
