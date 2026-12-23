package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.migration.MigrationFlags

/**
 * J2K's keys: `migrate_flags` (bit mask), `migrate_sources` (ids joined by "/", empty for the enabled sources),
 * `use_source_with_most` and `skip_pre_migration`.
 */
class PreferenceMigrationSettings(
    private val preferences: Preferences,
) : MigrationSettings {
    override fun read(): MigrationSettingsValues =
        MigrationSettingsValues(
            flags = MigrationFlags.fromBits(preferences.migrateFlags().get()),
            sourceIds =
                preferences
                    .migrationSources()
                    .get()
                    .split(SEPARATOR)
                    .mapNotNull { id -> id.toLongOrNull() }
                    .ifEmpty { null },
            isMostChapters = preferences.useSourceWithMost().get(),
            isPreMigrationSkipped = preferences.skipPreMigration().get(),
        )

    override fun write(values: MigrationSettingsValues) {
        preferences.migrateFlags().set(values.flags.toBits())
        preferences.migrationSources().set(values.sourceIds?.joinToString(SEPARATOR).orEmpty())
        preferences.useSourceWithMost().set(values.isMostChapters)
        preferences.skipPreMigration().set(values.isPreMigrationSkipped)
    }

    override fun browseChoices(): MigrationBrowseChoices =
        MigrationBrowseChoices(
            enabledLanguages = preferences.enabledLanguages().get(),
            hiddenIds = preferences.hiddenSources().get().toIds(),
            pinnedIds = preferences.pinnedCatalogues().get().toIds(),
        )

    private fun Set<String>.toIds(): Set<Long> = mapNotNullTo(mutableSetOf()) { id -> id.toLongOrNull() }

    private companion object {
        const val SEPARATOR = "/"
    }
}
