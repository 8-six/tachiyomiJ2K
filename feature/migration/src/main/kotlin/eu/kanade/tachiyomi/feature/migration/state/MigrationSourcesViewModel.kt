package eu.kanade.tachiyomi.feature.migration.state

import androidx.lifecycle.ViewModel
import eu.kanade.tachiyomi.core.data.migration.MigrationStore
import eu.kanade.tachiyomi.core.preferences.PreferenceValues.MigrationSourceOrder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * J2K's migration tab in Browse: lists the sources that hold library works with their counts, then one source's
 * works. The order is J2K's `migration_source_order`.
 */
class MigrationSourcesViewModel(
    private val store: MigrationStore,
    initialOrder: MigrationSourceOrder = MigrationSourceOrder.Alphabetically,
    private val onOrderChanged: (MigrationSourceOrder) -> Unit = {},
) : ViewModel() {
    private val _state = MutableStateFlow(MigrationSourcesUiState(order = initialOrder))

    val state: StateFlow<MigrationSourcesUiState> = _state.asStateFlow()

    fun onEvent(event: MigrationSourcesEvent) {
        _state.update { state -> state.reduce(event) }

        if (event is MigrationSourcesEvent.OrderSelected) onOrderChanged(event.order)
    }

    /** Reads the library; the screen calls it each time it shows, as J2K's tab reloads after a migration. */
    suspend fun refresh() {
        val works = store.libraryWorks()

        _state.update { state -> state.loaded(works) }
    }
}
