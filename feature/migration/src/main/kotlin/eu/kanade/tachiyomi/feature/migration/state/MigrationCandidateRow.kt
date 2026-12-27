package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

/** A work the user can migrate to: one of the library, or a result of [sourceName]. */
@Immutable
data class MigrationCandidateRow(
    val key: WorkKey,
    val title: String,
    val author: String? = null,
    val chapterCount: Int = 0,
    val sourceName: String? = null,
    val coverUrl: String? = null,
)
