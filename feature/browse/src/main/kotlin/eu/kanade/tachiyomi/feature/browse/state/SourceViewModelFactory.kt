package eu.kanade.tachiyomi.feature.browse.state

import dev.zacsweers.metro.Inject

/** Builds the browse ViewModel of the source a route names. */
@Inject
class SourceViewModelFactory(
    private val services: SourceServices,
) {
    fun create(
        sourceId: Long,
        isLatest: Boolean,
        initialSearch: SearchHistoryEntry? = null,
    ): SourceViewModel =
        SourceViewModel(sourceId = sourceId, isLatest = isLatest, services = services, initialSearch = initialSearch)
}
