package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.data.migration.MigrationLibraryWork

internal fun MigrationSourcesUiState.loaded(works: List<MigrationLibraryWork>): MigrationSourcesUiState {
    val groups = groupBySource(works, order)
    // A source whose last work left the library closes its list.
    val selected = selectedSourceId?.takeIf { id -> groups.any { group -> group.sourceId == id } }

    return copy(isLoading = false, sources = groups, selectedSourceId = selected)
}

internal fun MigrationSourcesUiState.reduce(event: MigrationSourcesEvent): MigrationSourcesUiState =
    when (event) {
        is MigrationSourcesEvent.SourceClicked -> copy(selectedSourceId = event.sourceId)
        MigrationSourcesEvent.SourceClosed -> copy(selectedSourceId = null)
        is MigrationSourcesEvent.OrderSelected -> copy(order = event.order, sources = sortSources(sources, event.order))
    }
