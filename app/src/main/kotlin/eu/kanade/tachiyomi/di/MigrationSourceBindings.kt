package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import eu.kanade.tachiyomi.core.data.migration.MigrationSourceFacts
import eu.kanade.tachiyomi.data.source.SavedSourceNames
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.obsoleteSourceIds

@BindingContainer
@ContributesTo(AppScope::class)
object MigrationSourceBindings {
    @Provides
    fun provideMigrationSourceFacts(
        extensionManager: ExtensionManager,
        sourceNames: SavedSourceNames,
    ): MigrationSourceFacts =
        MigrationSourceFacts(
            obsoleteIds = { obsoleteSourceIds(extensionManager.installed.value, extensionManager.statuses.value) },
            names = sourceNames,
        )
}
