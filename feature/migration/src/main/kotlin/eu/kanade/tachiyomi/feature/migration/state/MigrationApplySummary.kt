package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable

/** What a whole batch wrote. */
@Immutable
data class MigrationApplySummary(
    val writtenChapters: Int,
    val writtenHistoryEntries: Int,
    val linkedCategories: Int,
    val writtenTracking: Int,
    val downloadsReassociated: Int,
    val downloadsFailed: Int,
)
