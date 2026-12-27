package eu.kanade.tachiyomi.feature.migration.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.migration.MigrationStore
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.PreferenceValues.MigrationSourceOrder
import eu.kanade.tachiyomi.core.preferences.Preferences

@Inject
class MigrationViewModelFactory(
    private val store: MigrationStore,
    private val preferences: Preferences,
    private val sourceIcons: MigrationSourceIcons,
    private val trackers: MigrationTrackers,
    private val receipts: MigrationReceipts,
) {
    fun create(source: WorkKey): MigrationViewModel =
        MigrationViewModel(
            source = source,
            store = store,
            settings = PreferenceMigrationSettings(preferences),
            trackers = trackers,
            receipts = receipts,
        )

    fun createBatch(sources: List<WorkKey>): BatchMigrationViewModel =
        BatchMigrationViewModel(sources = sources, store = store, settings = PreferenceMigrationSettings(preferences))

    fun createSources(): MigrationSourcesViewModel {
        val order = preferences.migrationSourceOrder()

        return MigrationSourcesViewModel(
            store = store,
            initialOrder = MigrationSourceOrder.fromValue(order.get()),
            onOrderChanged = { picked -> order.set(picked.value) },
            icons = sourceIcons.icons,
        )
    }
}
