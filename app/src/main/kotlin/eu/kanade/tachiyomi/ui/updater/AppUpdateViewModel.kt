package eu.kanade.tachiyomi.ui.updater

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.updater.AppDownloadState
import eu.kanade.tachiyomi.data.updater.AppUpdateActions
import eu.kanade.tachiyomi.data.updater.AppUpdateCheck
import eu.kanade.tachiyomi.updater.AppUpdateResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

/** The update dialog of the main screen and the About page's "Check for updates". */
@Inject
class AppUpdateViewModel(
    private val check: AppUpdateCheck,
    private val actions: AppUpdateActions,
) : ViewModel() {
    private val _checkRunning = MutableStateFlow(false)
    private val _notices = Channel<AppUpdateNotice>(Channel.BUFFERED)

    val dialog: StateFlow<AppUpdateDialogState?> =
        combine(check.available, check.download, AppUpdateDialogState::fromUpdate)
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                AppUpdateDialogState.fromUpdate(check.available.value, check.download.value),
            )

    val checkRunning: StateFlow<Boolean> = _checkRunning.asStateFlow()

    val notices: Flow<AppUpdateNotice> = _notices.receiveAsFlow()

    // J2K checks when the app opens, as often as `last_app_check` allows; a failure stays quiet.
    init {
        viewModelScope.launch {
            try {
                check.run(isUserPrompt = false)
            } catch (_: IOException) {
                // The periodic check tries again.
            }
        }
    }

    fun checkNow() {
        if (_checkRunning.value) return

        _checkRunning.value = true
        viewModelScope.launch {
            val notice =
                try {
                    val result = check.run(isUserPrompt = true)

                    AppUpdateNotice.NoNewUpdate.takeUnless { result is AppUpdateResult.NewUpdate }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: IOException) {
                    AppUpdateNotice.CheckFailed
                } finally {
                    _checkRunning.value = false
                }

            notice?.let { found -> _notices.send(found) }
        }
    }

    fun onEvent(event: AppUpdateEvent) {
        when (event) {
            AppUpdateEvent.DownloadClicked -> {
                check.available.value?.let(actions::startDownload)
            }

            AppUpdateEvent.InstallClicked -> {
                (check.download.value as? AppDownloadState.Ready)?.let { ready -> actions.install(ready.apk) }
            }

            AppUpdateEvent.CancelClicked -> {
                actions.cancelDownload()
            }

            AppUpdateEvent.SkipClicked -> {
                check.skip()
            }
        }
    }
}
