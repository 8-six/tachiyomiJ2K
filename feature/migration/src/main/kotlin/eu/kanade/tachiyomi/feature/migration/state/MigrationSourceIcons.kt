package eu.kanade.tachiyomi.feature.migration.state

import kotlinx.coroutines.flow.Flow

/** Icon URLs by source id for J2K's migration source list. A source without one shows its first letter. */
interface MigrationSourceIcons {
    val icons: Flow<Map<Long, String>>
}
