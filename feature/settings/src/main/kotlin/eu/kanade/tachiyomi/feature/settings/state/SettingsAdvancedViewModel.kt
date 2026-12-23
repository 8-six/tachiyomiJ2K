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
 * Settings > Advanced: J2K's Dump crash logs, Clear WebView data behind a confirmation, the chapter cache, the library
 * refreshes and the network rows. The network client reads the same J2K keys (`doh_provider`, `default_user_agent`):
 * the user agent on every request, the DoH provider when the client is built.
 */
@Inject
@Suppress("LongParameterList") // One collaborator per Advanced action.
class SettingsAdvancedViewModel(
    preferences: Preferences,
    private val webViewData: WebViewDataCleaner,
    private val chapterCache: ChapterCacheStore,
    private val libraryRefresh: LibraryRefreshStarter,
    private val crashLogs: CrashLogDumper,
    private val dataCleaner: AdvancedDataCleaner,
    private val downloadedChapters: DownloadedChaptersCleaner,
    private val downloadIndex: DownloadIndexRefresher,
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

    @Suppress("CyclomaticComplexMethod", "LongMethod") // One flat branch per event.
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
            SettingsAdvancedEvent.ClearDatabaseOpened, SettingsAdvancedEvent.DebugInfoOpened -> {}

            SettingsAdvancedEvent.DumpLogsRequested -> {
                dumpLogs()
            }

            SettingsAdvancedEvent.ResultShown,
            SettingsAdvancedEvent.NoticeShown,
            SettingsAdvancedEvent.ChapterCacheResultShown,
            SettingsAdvancedEvent.LogShared,
            SettingsAdvancedEvent.DownloadCleanupResultShown,
            SettingsAdvancedEvent.DownloadsFoundShown,
            -> {
                _state.update { state -> state.consumed(event) }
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

            SettingsAdvancedEvent.ClearCookiesRequested -> {
                viewModelScope.launch {
                    dataCleaner.clearCookies()
                    _state.update { state -> state.copy(notice = SettingsAdvancedNotice.COOKIES_CLEARED) }
                }
            }

            SettingsAdvancedEvent.ClearCoverCacheRequested -> {
                viewModelScope.launch {
                    dataCleaner.clearCoverCache()
                    _state.update { state -> state.copy(notice = SettingsAdvancedNotice.COVERS_CLEARED) }
                }
            }

            is SettingsAdvancedEvent.LibraryRefreshRequested -> {
                libraryRefresh.start(event.target)
            }

            SettingsAdvancedEvent.RefreshDownloadsRequested -> {
                refreshDownloads()
            }

            is SettingsAdvancedEvent.CleanDownloadedChaptersRequested -> {
                cleanDownloadedChapters(
                    deleteRead = event.isDeletingRead,
                    deleteNonFavorite = event.isDeletingNonFavorite,
                )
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

    // A second tap while the folder is read would only read it twice.
    private fun refreshDownloads() {
        if (_state.value.isFindingDownloads) return

        _state.update { state ->
            state.copy(isFindingDownloads = true, notice = SettingsAdvancedNotice.FINDING_DOWNLOADS)
        }

        viewModelScope.launch {
            val found = downloadIndex.refresh()

            _state.update { state ->
                state.copy(
                    isFindingDownloads = false,
                    foundDownloads = found,
                    notice = if (found == null) SettingsAdvancedNotice.DOWNLOADS_UNREADABLE else state.notice,
                )
            }
        }
    }

    private fun cleanDownloadedChapters(
        deleteRead: Boolean,
        deleteNonFavorite: Boolean,
    ) {
        if (_state.value.isCleaningDownloads) return

        _state.update { state -> state.copy(isCleaningDownloads = true) }
        viewModelScope.launch {
            val removed =
                downloadedChapters.clean(removeRead = deleteRead, removeNonFavorite = deleteNonFavorite)

            _state.update { state ->
                state.copy(isCleaningDownloads = false, cleanedDownloadFolders = removed)
            }
        }
    }

    // A second tap while logcat is still read would write the same file twice.
    private fun dumpLogs() {
        if (_state.value.isDumpingLogs) return

        _state.update { state -> state.copy(isDumpingLogs = true) }
        viewModelScope.launch {
            val uri = crashLogs.dump()

            _state.update { state ->
                state.copy(
                    isDumpingLogs = false,
                    sharedLog = uri,
                    notice = if (uri == null) SettingsAdvancedNotice.LOGS_FAILED else state.notice,
                )
            }
        }
    }

    private suspend fun measureChapterCache() {
        val bytes = chapterCache.size()

        _state.update { state -> state.copy(chapterCacheBytes = bytes) }
    }
}

// Clears the one-shot value the screen just showed.
private fun SettingsAdvancedUiState.consumed(event: SettingsAdvancedEvent): SettingsAdvancedUiState =
    if (event == SettingsAdvancedEvent.ResultShown) {
        copy(isWebViewCleared = null)
    } else if (event == SettingsAdvancedEvent.NoticeShown) {
        copy(notice = null)
    } else if (event == SettingsAdvancedEvent.ChapterCacheResultShown) {
        copy(clearedCacheFiles = null)
    } else if (event == SettingsAdvancedEvent.DownloadCleanupResultShown) {
        copy(cleanedDownloadFolders = null)
    } else if (event == SettingsAdvancedEvent.DownloadsFoundShown) {
        copy(foundDownloads = null)
    } else {
        copy(sharedLog = null)
    }

/** OkHttp's header value check, which J2K ran before saving: tab and printable ASCII only. */
internal fun isValidUserAgent(value: String): Boolean = value.all { char -> char == '\t' || char in ' '..'~' }
