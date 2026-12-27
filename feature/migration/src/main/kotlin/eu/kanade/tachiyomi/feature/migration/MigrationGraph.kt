package eu.kanade.tachiyomi.feature.migration

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.migration.state.MigrationReceipts
import eu.kanade.tachiyomi.feature.migration.state.MigrationViewModelFactory

@ContributesTo(AppScope::class)
interface MigrationGraph {
    val migrationViewModelFactory: MigrationViewModelFactory

    val migrationReceipts: MigrationReceipts
}
