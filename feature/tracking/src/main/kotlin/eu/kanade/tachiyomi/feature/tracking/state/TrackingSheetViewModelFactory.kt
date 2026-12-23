package eu.kanade.tachiyomi.feature.tracking.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.tracking.TrackingIoDispatcher
import kotlinx.coroutines.CoroutineDispatcher

@Inject
class TrackingSheetViewModelFactory(
    private val catalog: TrackerCatalog,
    private val tracking: WorkTracking,
    private val refresher: TrackRefresher,
    @param:TrackingIoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    fun create(key: WorkKey): TrackingSheetViewModel =
        TrackingSheetViewModel(
            key = key,
            catalog = catalog,
            tracking = tracking,
            refresher = refresher,
            ioDispatcher = ioDispatcher,
        )
}
