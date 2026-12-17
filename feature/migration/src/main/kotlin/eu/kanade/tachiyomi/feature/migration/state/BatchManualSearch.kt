package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

/** J2K's "Search manually" for one row: a query over the picked sources and the results to pick from. */
@Immutable
data class BatchManualSearch(
    val item: WorkKey,
    val query: String,
    val isSearching: Boolean = false,
    val results: List<MigrationCandidateRow> = emptyList(),
    val hasFailed: Boolean = false,
    val isPreparing: Boolean = false,
    val hasNoChapters: Boolean = false,
)
