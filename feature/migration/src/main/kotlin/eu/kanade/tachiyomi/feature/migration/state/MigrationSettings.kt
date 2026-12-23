package eu.kanade.tachiyomi.feature.migration.state

/** Where the pre-migration choices live between migrations. */
interface MigrationSettings {
    fun read(): MigrationSettingsValues

    fun write(values: MigrationSettingsValues)

    fun browseChoices(): MigrationBrowseChoices
}
