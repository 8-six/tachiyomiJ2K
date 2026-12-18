package eu.kanade.tachiyomi.data.updater

import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.updater.AppUpdateChannel
import eu.kanade.tachiyomi.updater.AppUpdateChecker
import eu.kanade.tachiyomi.updater.AppUpdateResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Runs J2K's update checks and keeps, for this process, the update that the dialog offers and its download. Automatic
 * checks are limited by `last_app_check`; a check the user asked for always runs.
 */
class AppUpdateCheck(
    private val source: AppUpdateSource,
    private val lastCheck: Preference<Long>,
    private val channel: () -> AppUpdateChannel,
    private val clock: () -> Long,
) {
    private val _available = MutableStateFlow<AppUpdateResult.NewUpdate?>(null)
    private val _download = MutableStateFlow<AppDownloadState>(AppDownloadState.Idle)
    private val skipped = MutableStateFlow<String?>(null)

    /** The update to offer, null when there is none or the user skipped it. */
    val available: StateFlow<AppUpdateResult.NewUpdate?> = _available.asStateFlow()

    val download: StateFlow<AppDownloadState> = _download.asStateFlow()

    /** Throws `IOException` when GitHub can't be read. */
    suspend fun run(isUserPrompt: Boolean): AppUpdateResult {
        val current = channel()
        val now = clock()

        if (!isUserPrompt && !AppUpdateChecker.isDue(current, lastCheckMillis = lastCheck.get(), nowMillis = now)) {
            return AppUpdateResult.NoNewUpdate
        }

        val result = source.check(current)

        lastCheck.set(now)

        if (result is AppUpdateResult.NewUpdate && (isUserPrompt || result.apkUrl != skipped.value)) {
            _available.value = result
        }

        return result
    }

    /** Hides the update until a newer one comes or the user checks again. */
    fun skip() {
        // The APK's name holds the version, or the commit for the rolling nightly release.
        skipped.value = _available.value?.apkUrl
        _available.value = null
        _download.value = AppDownloadState.Idle
    }

    fun onDownload(state: AppDownloadState) {
        _download.update { state }
    }
}
