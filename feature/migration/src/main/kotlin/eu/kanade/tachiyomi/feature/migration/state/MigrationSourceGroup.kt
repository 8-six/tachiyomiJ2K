package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.migration.MigrationLibraryWork

/** One row of J2K's migration source list: a source and its library works. [name] is null when not installed. */
@Immutable
data class MigrationSourceGroup(
    val sourceId: Long,
    val name: String?,
    val language: String,
    val works: List<MigrationLibraryWork>,
) {
    val isInstalled: Boolean
        get() = name != null

    /** J2K shows a missing source by its id. */
    val displayName: String
        get() = name ?: sourceId.toString()
}
