package eu.kanade.tachiyomi.feature.browse.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.feature.browse.BrowseClock
import eu.kanade.tachiyomi.feature.browse.BrowseDefaultDispatcher
import kotlinx.coroutines.CoroutineDispatcher

/** Builds the global search of a query; each screen gets its own coordinator, so its limit is per search screen. */
@Inject
class GlobalSearchViewModelFactory(
    private val services: SourceServices,
    private val clock: BrowseClock,
    @param:BrowseDefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    fun create(query: String): GlobalSearchViewModel =
        GlobalSearchViewModel(
            initialQuery = query,
            services = services,
            coordinator = GlobalSearchCoordinator(dispatcher),
            clock = clock,
        )
}
