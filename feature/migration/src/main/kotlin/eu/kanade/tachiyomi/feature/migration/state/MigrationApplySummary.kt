package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable

@Immutable
data class MigrationApplySummary(
    val destinationTitle: String,
    val writtenChapters: Int,
    val writtenHistoryEntries: Int,
    val linkedCategories: Int,
    val writtenTracking: Int,
    val downloadsReassociated: Int,
    val downloadsFailed: Int,
)
