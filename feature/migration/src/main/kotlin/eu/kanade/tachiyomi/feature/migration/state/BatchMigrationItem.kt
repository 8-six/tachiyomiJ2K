package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

@Immutable
data class BatchMigrationItem(
    val key: WorkKey,
    val title: String,
    val sourceName: String? = null,
    val chapterCount: Int = 0,
    val coverUrl: String? = null,
    val status: BatchMigrationStatus = BatchMigrationStatus.WAITING,
    val destination: MigrationCandidateRow? = null,
) {
    /** The destination a migrate applies to; a skipped or unmatched row has none. */
    val foundDestination: WorkKey?
        get() = if (status == BatchMigrationStatus.FOUND) destination?.key else null
}
