package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable

/** What the confirmation says of a ready plan. */
@Immutable
data class MigrationPlanSummary(
    val readCount: Int = 0,
    val history: Int = 0,
    val categories: Int = 0,
    val tracking: Int = 0,
    val downloads: Int = 0,
    /** The chapters without a pair at the destination, by number or else by title. */
    val unmatched: List<String> = emptyList(),
    /** The downloads a move leaves behind. */
    val downloadsLeft: Int = 0,
)
