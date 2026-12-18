package eu.kanade.tachiyomi.feature.settings.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Settings > Advanced actions that do work: J2K's Clear WebView data, behind a confirmation. */
@Inject
class SettingsAdvancedViewModel(
    private val webViewData: WebViewDataCleaner,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsAdvancedUiState())

    val state: StateFlow<SettingsAdvancedUiState> = _state.asStateFlow()

    fun onEvent(event: SettingsAdvancedEvent) {
        when (event) {
            SettingsAdvancedEvent.ClearWebViewRequested -> {
                _state.update { state -> state.copy(isClearWebViewConfirmVisible = !state.isClearingWebView) }
            }

            SettingsAdvancedEvent.ClearWebViewDismissed -> {
                _state.update { state -> state.copy(isClearWebViewConfirmVisible = false) }
            }

            SettingsAdvancedEvent.ClearWebViewConfirmed -> {
                clearWebView()
            }

            // Navigation, handled by the screen.
            SettingsAdvancedEvent.ClearDatabaseOpened -> {}

            SettingsAdvancedEvent.ResultShown -> {
                _state.update { state -> state.copy(isWebViewCleared = null) }
            }
        }
    }

    private fun clearWebView() {
        if (_state.value.isClearingWebView) return

        _state.update { state -> state.copy(isClearWebViewConfirmVisible = false, isClearingWebView = true) }
        viewModelScope.launch {
            val isCleared = webViewData.clear()

            _state.update { state -> state.copy(isClearingWebView = false, isWebViewCleared = isCleared) }
        }
    }
}
