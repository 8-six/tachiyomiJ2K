package eu.kanade.tachiyomi.feature.migration.state

/** Keeps the choices for one screen only; previews and tests use it. */
class InMemoryMigrationSettings(
    private var values: MigrationSettingsValues = MigrationSettingsValues(),
) : MigrationSettings {
    override fun read(): MigrationSettingsValues = values

    override fun write(values: MigrationSettingsValues) {
        this.values = values
    }
}
