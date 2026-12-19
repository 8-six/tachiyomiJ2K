package eu.kanade.tachiyomi.feature.more.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** J2K's overflow menu state: only incognito mode lives here, the other entries are plain links. */
@Inject
class MoreViewModel(
    private val preferences: Preferences,
) : ViewModel() {
    val state: StateFlow<MoreUiState> =
        preferences
            .incognitoMode()
            .changes()
            .map { isIncognito -> MoreUiState(isIncognito = isIncognito) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = MoreUiState(isIncognito = preferences.incognitoMode().get()),
            )

    fun setIncognito(isEnabled: Boolean) {
        preferences.incognitoMode().set(isEnabled)
    }
}
