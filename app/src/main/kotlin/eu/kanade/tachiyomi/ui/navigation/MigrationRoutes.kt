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

/** A finished migration returns to the list it was started from: the migration sources, or else the library. */
internal fun isMigrationOrigin(route: NavKey): Boolean = route is LibraryRoute || route == MigrationSourcesRoute
