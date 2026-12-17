package eu.kanade.tachiyomi.feature.migration.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.migration.MigrationStore
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences

@Inject
class MigrationViewModelFactory(
    private val store: MigrationStore,
    private val preferences: Preferences,
) {
    fun create(source: WorkKey): MigrationViewModel =
        MigrationViewModel(source = source, store = store, settings = PreferenceMigrationSettings(preferences))

    fun createBatch(sources: List<WorkKey>): BatchMigrationViewModel =
        BatchMigrationViewModel(sources = sources, store = store, settings = PreferenceMigrationSettings(preferences))
}
