package eu.kanade.tachiyomi.feature.webview.state

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class WebViewViewModel(
    val url: String,
    initialTitle: String = "",
) : ViewModel() {
    private val _state = MutableStateFlow(WebViewUiState(title = initialTitle))

    val state: StateFlow<WebViewUiState> = _state.asStateFlow()

    fun onEvent(event: WebViewEvent) {
        _state.update { state -> state.reduce(event) }
    }
}
