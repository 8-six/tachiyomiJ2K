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
    val savedName: String? = null,
) {
    val isInstalled: Boolean
        get() = name != null

    /** A source J2K's "Obsolete" order puts first: not installed, or orphaned by its repositories. */
    val isStale: Boolean
        get() = !isInstalled || isObsolete

    /** A missing source goes by the name it had; only one that never had a name shows its id, as J2K does. */
    val displayName: String
        get() = name ?: savedName ?: sourceId.toString()
}
