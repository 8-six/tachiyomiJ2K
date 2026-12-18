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
) : ViewModel() {
    private val _state = MutableStateFlow(TrackerDetailsUiState(settings = preferences.read()))

    val state: StateFlow<TrackerDetailsUiState> = _state.asStateFlow()

    fun onEvent(event: TrackerDetailsEvent) {
        _state.update { it.reduce(event) }

        when (event) {
            is TrackerDetailsEvent.Toggled -> preferences.setEnabled(event.option, event.isEnabled)
            is TrackerDetailsEvent.FieldsPicked -> preferences.setFields(event.keys)
            is TrackerDetailsEvent.CoverSelectionPicked -> preferences.setCoverSelection(event.value)
            is TrackerDetailsEvent.TagsModePicked -> preferences.setTagsMode(event.value)
            is TrackerDetailsEvent.MinTagRankPicked -> preferences.setMinTagRank(event.value)
            is TrackerDetailsEvent.DialogOpened, TrackerDetailsEvent.DialogDismissed -> Unit
        }

        _state.update { it.copy(settings = preferences.read()) }
    }
}
