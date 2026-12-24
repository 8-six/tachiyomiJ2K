package eu.kanade.tachiyomi.ui.updater

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.updater.AppDownloadState
import eu.kanade.tachiyomi.data.updater.AppUpdateActions
import eu.kanade.tachiyomi.data.updater.AppUpdateCheck
import eu.kanade.tachiyomi.feature.more.state.UpdateCheckStatus
import eu.kanade.tachiyomi.updater.AppUpdateRateLimitedException
import eu.kanade.tachiyomi.updater.AppUpdateResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

private const val CHECK_TIMEOUT_MILLIS = 30_000L

/** The update dialog of the main screen and the About page's "Check for updates". */
@Inject
class AppUpdateViewModel(
    private val check: AppUpdateCheck,
    private val actions: AppUpdateActions,
) : ViewModel() {
    private val _checkStatus = MutableStateFlow(UpdateCheckStatus.IDLE)

    val dialog: StateFlow<AppUpdateDialogState?> =
        combine(check.available, check.download, AppUpdateDialogState::fromUpdate)
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                AppUpdateDialogState.fromUpdate(check.available.value, check.download.value),
            )

    val checkStatus: StateFlow<UpdateCheckStatus> = _checkStatus.asStateFlow()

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
        if (_checkStatus.value == UpdateCheckStatus.CHECKING) return

        _checkStatus.value = UpdateCheckStatus.CHECKING
        viewModelScope.launch { _checkStatus.value = askedCheck() }
    }

    // Every way the check can end is an answer on the row, also a connection that never replies.
    private suspend fun askedCheck(): UpdateCheckStatus =
        try {
            when (withTimeoutOrNull(CHECK_TIMEOUT_MILLIS) { check.run(isUserPrompt = true) }) {
                null -> UpdateCheckStatus.FAILED

                // The dialog says it.
                is AppUpdateResult.NewUpdate -> UpdateCheckStatus.IDLE

                AppUpdateResult.NoNewUpdate -> UpdateCheckStatus.UP_TO_DATE
            }
        } catch (_: AppUpdateRateLimitedException) {
            UpdateCheckStatus.RATE_LIMITED
        } catch (_: IOException) {
            UpdateCheckStatus.FAILED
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
