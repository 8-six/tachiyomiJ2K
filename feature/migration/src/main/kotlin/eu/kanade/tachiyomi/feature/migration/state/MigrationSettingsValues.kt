package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.domain.migration.MigrationFlags

/** The stored pre-migration choices; a null [sourceIds] means every installed source, as J2K's empty list does. */
data class MigrationSettingsValues(
    val flags: MigrationFlags = MigrationFlags(),
    val sourceIds: List<Long>? = null,
    val isMostChapters: Boolean = false,
    val isPreMigrationSkipped: Boolean = false,
)
