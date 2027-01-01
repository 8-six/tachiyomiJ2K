package eu.kanade.tachiyomi.feature.tracking.state

import androidx.lifecycle.ViewModel
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** J2K's tracker details screen: what is synced from trackers to a work, and how. */
@Inject
class TrackerDetailsViewModel(
    private val preferences: TrackerDetailsPreferences,
    catalog: TrackerCatalog,
) : ViewModel() {
    private val _state =
        MutableStateFlow(
            TrackerDetailsUiState(
                settings = preferences.read(),
                trackerNames = catalog.services.associate { it.id.toString() to it.name },
            ),
        )

    val state: StateFlow<TrackerDetailsUiState> = _state.asStateFlow()

    fun onEvent(event: TrackerDetailsEvent) {
        _state.update { it.reduce(event) }

        when (event) {
            is TrackerDetailsEvent.Toggled -> preferences.setEnabled(event.option, event.isEnabled)

            is TrackerDetailsEvent.FieldsPicked -> preferences.setFields(event.keys)

            is TrackerDetailsEvent.TrackerSaved -> save(event)

            is TrackerDetailsEvent.CoverSelectionPicked -> preferences.setCoverSelection(event.value)

            is TrackerDetailsEvent.TagsModePicked -> preferences.setTagsMode(event.value)

            is TrackerDetailsEvent.MinTagRankPicked -> preferences.setMinTagRank(event.value)

            is TrackerDetailsEvent.OrderSaved -> preferences.setOrder(event.order, event.items)

            is TrackerDetailsEvent.MangaBakaPicked -> preferences.setMangaBaka(event.details)

            TrackerDetailsEvent.Restored -> preferences.restoreDefaults()

            is TrackerDetailsEvent.DialogOpened,
            is TrackerDetailsEvent.TrackerOpened,
            TrackerDetailsEvent.DialogDismissed,
            -> Unit
        }

        _state.update { it.copy(settings = preferences.read()) }
    }

    // A tracker that is turned off keeps its details, for when it is used again.
    private fun save(event: TrackerDetailsEvent.TrackerSaved) {
        val order = _state.value.settings.items(TrackerDetailsOrder.TRACKERS)
        val changed =
            order.map { item ->
                if (item.key == event.syncId.toString()) item.copy(isEnabled = event.isUsed) else item
            }

        if (event.isUsed) preferences.setTrackerFields(event.syncId, event.fields)

        if (changed != order) preferences.setOrder(TrackerDetailsOrder.TRACKERS, changed)
    }
}
