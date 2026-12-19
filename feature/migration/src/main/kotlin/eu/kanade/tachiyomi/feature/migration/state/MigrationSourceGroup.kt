package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.migration.MigrationLibraryWork

/**
 * One row of J2K's migration source list: a source and its library works. [name] is null when not installed;
 * [isObsolete] marks an installed source whose extension no repository offers any more, J2K's orphaned source.
 */
@Immutable
data class MigrationSourceGroup(
    val sourceId: Long,
    val name: String?,
    val language: String,
    val works: List<MigrationLibraryWork>,
    val isObsolete: Boolean = false,
) {
    val isInstalled: Boolean
        get() = name != null

    /** A source J2K's "Obsolete" order puts first: not installed, or orphaned by its repositories. */
    val isStale: Boolean
        get() = !isInstalled || isObsolete

    /** J2K shows a missing source by its id. */
    val displayName: String
        get() = name ?: sourceId.toString()
}
