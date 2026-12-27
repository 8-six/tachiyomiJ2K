package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.migration.MigrationMode

/** What one finished migration did, for the notice on the new work's page and the sheet it opens. */
@Immutable
data class MigrationReceipt(
    val source: MigrationSide,
    val destination: MigrationSide,
    val mode: MigrationMode,
    val readCount: Int = 0,
    val bookmarkCount: Int = 0,
    val history: Int = 0,
    val categories: List<String> = emptyList(),
    val tracking: Int = 0,
    val trackerNames: List<String> = emptyList(),
    val editedFields: List<MigrationEditedField> = emptyList(),
    val downloads: Int = 0,
    val downloadsFailed: Int = 0,
    val unmatched: List<String> = emptyList(),
    val downloadsLeft: Int = 0,
    val downloadsLeftBytes: Long = 0,
) {
    /** Whether something of the old work did not come along. */
    val hasWarnings: Boolean
        get() = unmatched.isNotEmpty() || downloadsLeft > 0 || downloadsFailed > 0
}
