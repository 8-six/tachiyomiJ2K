package eu.kanade.tachiyomi.feature.browse.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.logging.Level
import java.util.logging.Logger

/** J2K's two source category rows of Settings > Browse: the manager and the category of the global search. */
@Inject
class SourceCategorySettingsViewModel(
    preferences: Preferences,
    sources: BrowseSources,
) : ViewModel() {
    private val categories =
        SourceCategoryEditor(
            preferences = preferences,
            active = preferences.globalSearchSourceCategory(),
            sources = sources,
        )
    private val _state = MutableStateFlow(SourceCategoryState())
    private val _activeCategory = MutableStateFlow(preferences.globalSearchSourceCategory().get())
    private val logger = Logger.getLogger(SourceCategorySettingsViewModel::class.java.name)

    internal val state: StateFlow<SourceCategoryState> = _state.asStateFlow()

    /** The category the global search is limited to, blank for every source. */
    val activeCategory: StateFlow<String> = _activeCategory.asStateFlow()

    init {
        viewModelScope.launch {
            categories.state
                .catch { error -> logger.log(Level.WARNING, "Source categories failed to load", error) }
                .collect { category ->
                    _state.update { category }
                    _activeCategory.value = category.active
                }
        }
    }

    fun openManager() {
        onEvent(SourceCategoryEvent.ManagerOpened)
    }

    /** The picker, or the manager while there is no category to pick, as J2K does. */
    fun openPicker() {
        onEvent(SourceCategoryEvent.PickerOpened)
    }

    internal fun onEvent(event: SourceCategoryEvent) {
        categories.onEvent(event)
    }
}
