package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

@Immutable
data class MigrationCandidateRow(
    val key: WorkKey,
    val title: String,
    val author: String? = null,
    val chapterCount: Int = 0,
    val sourceName: String? = null,
)
