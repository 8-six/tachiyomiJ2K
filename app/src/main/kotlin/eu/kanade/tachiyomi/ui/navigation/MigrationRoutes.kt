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
