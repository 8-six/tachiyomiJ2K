package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.domain.WorkKey

/** One picked work opens J2K's single migration; several open the batch list. */
internal fun migrationRouteFor(keys: List<WorkKey>): NavKey? =
    when (keys.size) {
        0 -> null
        1 -> keys.single().let { key -> MigrationRoute(sourceId = key.sourceId, path = key.path) }
        else -> BatchMigrationRoute.forWorks(keys)
    }

/**
 * A finished migration returns to the list it was started from: the migration sources, on their own screen or in the
 * Browse sheet, or else the library, filtered or not.
 */
internal fun isMigrationOrigin(route: NavKey): Boolean =
    route is LibraryRoute || route is FilteredLibraryRoute || route == BrowseRoute || route == MigrationSourcesRoute
