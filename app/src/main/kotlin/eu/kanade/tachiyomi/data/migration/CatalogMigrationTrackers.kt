package eu.kanade.tachiyomi.data.migration

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.feature.migration.state.MigrationTrackers
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog

/** A migration names the trackers as the tracking sheet does. */
@Inject
@ContributesBinding(AppScope::class)
class CatalogMigrationTrackers(
    private val catalog: TrackerCatalog,
) : MigrationTrackers {
    override fun name(syncId: Int): String? = catalog.service(syncId)?.name
}
