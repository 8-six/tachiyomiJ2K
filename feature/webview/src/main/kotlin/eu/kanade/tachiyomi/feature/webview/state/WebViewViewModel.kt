package eu.kanade.tachiyomi.feature.webview.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WebViewViewModel(
    val request: WebViewRequest,
    private val siteData: WebSiteData = WebSiteData { false },
) : ViewModel() {
    private val _state = MutableStateFlow(WebViewUiState(title = request.title, url = request.url))

    val state: StateFlow<WebViewUiState> = _state.asStateFlow()

    val url: String
        get() = request.url

    fun onEvent(event: WebViewEvent) {
        _state.update { state -> state.reduce(event) }

        if (event == WebViewEvent.ClearDataConfirmed) clearSiteData()
    }

    private fun clearSiteData() {
        val pageUrl = _state.value.url.ifBlank { request.url }

        viewModelScope.launch {
            if (siteData.clear(pageUrl)) _state.update { state -> state.dataCleared() }
        }
    }
}
