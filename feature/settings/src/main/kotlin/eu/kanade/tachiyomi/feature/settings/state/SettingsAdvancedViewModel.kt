package eu.kanade.tachiyomi.feature.settings.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Settings > Advanced: J2K's Clear WebView data, behind a confirmation, the chapter cache, the library refreshes and
 * the network rows. The network client reads the same J2K keys (`doh_provider`, `default_user_agent`): the user agent
 * on every request, the DoH provider when the client is built.
 */
@Inject
class SettingsAdvancedViewModel(
    preferences: Preferences,
    private val webViewData: WebViewDataCleaner,
    private val chapterCache: ChapterCacheStore,
    private val libraryRefresh: LibraryRefreshStarter,
) : ViewModel() {
    private val dohPreference = preferences.dohProvider()
    private val userAgentPreference = preferences.defaultUserAgent()
    private val _state = MutableStateFlow(SettingsAdvancedUiState().withNetwork())

    val state: StateFlow<SettingsAdvancedUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            merge(dohPreference.changes(), userAgentPreference.changes()).collect {
                _state.update { state -> state.withNetwork() }
            }
        }

        viewModelScope.launch { measureChapterCache() }
    }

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

            SettingsAdvancedEvent.NoticeShown -> {
                _state.update { state -> state.copy(notice = null) }
            }

            is SettingsAdvancedEvent.DohProviderChanged -> {
                changeDohProvider(event.provider)
            }

            SettingsAdvancedEvent.DohProviderRestored -> {
                changeDohProvider(dohPreference.defaultValue())
            }

            is SettingsAdvancedEvent.UserAgentChanged -> {
                changeUserAgent(event.value)
            }

            SettingsAdvancedEvent.UserAgentRestored -> {
                userAgentPreference.delete()
                _state.update { state -> state.withNetwork() }
            }

            SettingsAdvancedEvent.ClearChapterCacheRequested -> {
                clearChapterCache()
            }

            SettingsAdvancedEvent.ChapterCacheResultShown -> {
                _state.update { state -> state.copy(clearedCacheFiles = null) }
            }

            is SettingsAdvancedEvent.LibraryRefreshRequested -> {
                libraryRefresh.start(event.target)
            }
        }
    }

    private fun changeDohProvider(provider: Int) {
        if (provider == dohPreference.get()) return

        if (provider == dohPreference.defaultValue()) dohPreference.delete() else dohPreference.set(provider)
        _state.update { state -> state.withNetwork().copy(notice = SettingsAdvancedNotice.RESTART_REQUIRED) }
    }

    private fun changeUserAgent(value: String) {
        val trimmed = value.trim()

        if (trimmed.isEmpty() || trimmed == userAgentPreference.defaultValue()) {
            userAgentPreference.delete()
            _state.update { state -> state.withNetwork() }
        } else if (isValidUserAgent(trimmed)) {
            userAgentPreference.set(trimmed)
            _state.update { state -> state.withNetwork() }
        } else {
            _state.update { state -> state.copy(notice = SettingsAdvancedNotice.USER_AGENT_INVALID) }
        }
    }

    private fun SettingsAdvancedUiState.withNetwork(): SettingsAdvancedUiState {
        val agent = userAgentPreference.get()

        return copy(
            dohProvider = dohPreference.get(),
            userAgent = agent,
            isUserAgentModified = agent != userAgentPreference.defaultValue(),
        )
    }

    private fun clearWebView() {
        if (_state.value.isClearingWebView) return

        _state.update { state -> state.copy(isClearWebViewConfirmVisible = false, isClearingWebView = true) }
        viewModelScope.launch {
            val isCleared = webViewData.clear()

            _state.update { state -> state.copy(isClearingWebView = false, isWebViewCleared = isCleared) }
        }
    }

    private fun clearChapterCache() {
        if (_state.value.isClearingChapterCache) return

        _state.update { state -> state.copy(isClearingChapterCache = true) }
        viewModelScope.launch {
            val deleted = chapterCache.clear() ?: CHAPTER_CACHE_CLEAR_FAILED

            _state.update { state -> state.copy(isClearingChapterCache = false, clearedCacheFiles = deleted) }
            measureChapterCache()
        }
    }

    private suspend fun measureChapterCache() {
        val bytes = chapterCache.size()

        _state.update { state -> state.copy(chapterCacheBytes = bytes) }
    }
}

/** OkHttp's header value check, which J2K ran before saving: tab and printable ASCII only. */
internal fun isValidUserAgent(value: String): Boolean = value.all { char -> char == '\t' || char in ' '..'~' }
