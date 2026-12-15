package eu.kanade.tachiyomi.feature.migration.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.migration.MigrationStore
import eu.kanade.tachiyomi.core.domain.WorkKey

@Inject
class MigrationViewModelFactory(
    private val store: MigrationStore,
) {
    fun create(source: WorkKey): MigrationViewModel = MigrationViewModel(source = source, store = store)
}
