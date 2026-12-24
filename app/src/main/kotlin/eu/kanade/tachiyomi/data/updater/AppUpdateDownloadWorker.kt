package eu.kanade.tachiyomi.data.updater

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.updater.AppUpdateDownloader
import eu.kanade.tachiyomi.updater.AppUpdateResult
import eu.kanade.tachiyomi.updater.GithubRelease
import kotlinx.coroutines.CancellationException
import java.io.File
import java.io.IOException

/** J2K's `AppDownloadInstallJob`: downloads the update in the foreground, verifies it and installs it. */
class AppUpdateDownloadWorker(
    context: Context,
    params: WorkerParameters,
    private val check: AppUpdateCheck,
    private val downloader: AppUpdateDownloader,
    private val scheduler: AppUpdateScheduler,
    private val preferences: Preferences,
) : CoroutineWorker(context, params) {
    private val notifier = AppUpdateNotifier(context)

    override suspend fun getForegroundInfo(): ForegroundInfo = foregroundInfo(percent = null)

    override suspend fun doWork(): Result {
        val isIdle = inputData.getBoolean(KEY_IDLE, false)

        return when {
            !isIdle -> updateFromInput()?.let { update -> download(update, isIdle = false) } ?: Result.failure()
            !applicationContext.packageManager.canRequestPackageInstalls() -> Result.failure()
            isMeteredNotAllowed() -> Result.retry()
            else -> idleDownload()
        }
    }

    private suspend fun idleDownload(): Result =
        try {
            when (val result = check.run(isUserPrompt = true)) {
                is AppUpdateResult.NewUpdate -> download(result, isIdle = true)
                AppUpdateResult.NoNewUpdate -> Result.success()
            }
        } catch (_: IOException) {
            Result.retry()
        }

    private suspend fun download(
        update: AppUpdateResult.NewUpdate,
        isIdle: Boolean,
    ): Result {
        notifier.cancel()
        check.onDownload(AppDownloadState.Running(percent = 0))

        return try {
            setForeground(foregroundInfo(percent = 0))
            val target = File(applicationContext.cacheDir, APK_PATH)

            downloader.downloadProfile(update = update, target = AppUpdateInstaller.profileOf(target))
            val apk =
                downloader.download(update = update, target = target) { percent ->
                    check.onDownload(AppDownloadState.Running(percent))
                    setForegroundAsync(foregroundInfo(percent))
                }

            check.onDownload(AppDownloadState.Ready(apk))

            if (isIdle) scheduler.installQuietly(apk) else scheduler.install(apk)

            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            check.onDownload(AppDownloadState.Failed)
            notifier.onDownloadError()
            Result.failure()
        } catch (_: IllegalStateException) {
            // Android 12 refuses a foreground service started from the background.
            Result.retry()
        } finally {
            // Cancelled or refused: the dialog offers the download again.
            if (check.download.value is AppDownloadState.Running) check.onDownload(AppDownloadState.Idle)
        }
    }

    private fun isMeteredNotAllowed(): Boolean =
        preferences.appShouldAutoUpdate().get() != AppUpdatePolicy.AUTO_UPDATE_ALWAYS &&
            applicationContext.getSystemService(ConnectivityManager::class.java).isActiveNetworkMetered

    private fun updateFromInput(): AppUpdateResult.NewUpdate? = updateOf(inputData::getString)

    private fun foregroundInfo(percent: Int?): ForegroundInfo =
        notifier.foregroundInfo(
            percent = percent,
            cancel = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id),
        )

    companion object {
        const val KEY_IDLE = "idle_run"
        private const val KEY_APK_URL = "apk_url"
        private const val KEY_CHECKSUMS_URL = "checksums_url"
        private const val KEY_PROFILE_URL = "profile_url"
        private const val KEY_VERSION = "version"
        private const val KEY_RELEASE_LINK = "release_link"
        const val APK_PATH = "app_update.apk"

        fun inputOf(update: AppUpdateResult.NewUpdate): Data =
            Data
                .Builder()
                .apply { valuesOf(update).forEach { (key, value) -> putString(key, value) } }
                .build()

        /** [update] as the extras of the notification's Download button. */
        fun putUpdate(
            intent: Intent,
            update: AppUpdateResult.NewUpdate,
        ): Intent = intent.apply { valuesOf(update).forEach { (key, value) -> putExtra(key, value) } }

        /** The update that [inputOf] or [putUpdate] stored, or null when there is none. */
        fun updateOf(read: (String) -> String?): AppUpdateResult.NewUpdate? {
            val apkUrl = read(KEY_APK_URL) ?: return null

            return AppUpdateResult.NewUpdate(
                release =
                    GithubRelease(
                        version = read(KEY_VERSION).orEmpty(),
                        releaseLink = read(KEY_RELEASE_LINK).orEmpty(),
                    ),
                apkUrl = apkUrl,
                checksumsUrl = read(KEY_CHECKSUMS_URL),
                profileUrl = read(KEY_PROFILE_URL),
            )
        }

        private fun valuesOf(update: AppUpdateResult.NewUpdate): List<Pair<String, String?>> =
            listOf(
                KEY_APK_URL to update.apkUrl,
                KEY_CHECKSUMS_URL to update.checksumsUrl,
                KEY_PROFILE_URL to update.profileUrl,
                KEY_VERSION to update.release.version,
                KEY_RELEASE_LINK to update.release.releaseLink,
            )
    }
}
