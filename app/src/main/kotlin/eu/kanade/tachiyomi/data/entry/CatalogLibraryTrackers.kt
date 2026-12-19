package eu.kanade.tachiyomi.data.entry

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.feature.library.state.LibraryTracker
import eu.kanade.tachiyomi.feature.library.state.LibraryTrackers
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog

/** The library's tracker filter lists the trackers of the app's catalog that have an account. */
@Inject
@ContributesBinding(AppScope::class)
class CatalogLibraryTrackers(
    private val catalog: TrackerCatalog,
) : LibraryTrackers {
    override fun loggedIn(): List<LibraryTracker> =
        catalog
            .ordered()
            .filter { service -> service.isLogged }
            .map { service -> LibraryTracker(id = service.id.toLong(), name = service.name) }
}
