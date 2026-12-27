package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.migration.MigrationMode

@Immutable
data class MigrationUiState(
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val page: MigrationPage = MigrationPage.WORKS,
    /** The work to migrate. */
    val work: MigrationSide? = null,
    val destination: MigrationSide? = null,
    val libraryRows: List<MigrationCandidateRow> = emptyList(),
    val onlineRows: List<MigrationCandidateRow> = emptyList(),
    val isSearching: Boolean = false,
    val hasSearchFailed: Boolean = false,
    val failedSources: Int = 0,
    val query: String = "",
    val options: MigrationOptions = MigrationOptions(),
    val isPlanning: Boolean = false,
    val plan: MigrationPlanSummary? = null,
    val error: MigrationError? = null,
    val confirming: MigrationMode? = null,
    val isApplying: Boolean = false,
    /** Set once the work has moved, which closes the sheet. */
    val receipt: MigrationReceipt? = null,
) {
    /** Whether Move and Copy can run now. */
    val isReady: Boolean
        get() = plan != null && !isPlanning && !isApplying && receipt == null

    /** The works the user could migrate to instead. */
    val otherCount: Int
        get() = (libraryRows + onlineRows).distinctBy { row -> row.key }.count { row -> row.key != destination?.key }
}
