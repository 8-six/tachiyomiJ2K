package eu.kanade.tachiyomi.data.updater

import android.app.Application
import android.util.Log
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.updater.AppUpdateChannel
import eu.kanade.tachiyomi.updater.AppUpdateResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.time.toJavaDuration

/** Schedules J2K's periodic update check and runs the download and install of an update. */
@SingleIn(AppScope::class)
@Inject
@ContributesBinding(AppScope::class)
class AppUpdateScheduler(
    private val application: Application,
    private val preferences: Preferences,
    private val installer: AppUpdateInstaller,
    @param:ApplicationScope private val scope: CoroutineScope,
) : AppUpdateActions {
    private var installJob: Job? = null
    private val workManager: WorkManager by lazy { WorkManager.getInstance(application) }

    fun startScheduling() {
        schedule()
        scope.launch {
            combine(
                flow = preferences.checkForNightly().changes(),
                flow2 = preferences.checkForBetas().changes(),
            ) { _, _ -> }
                .drop(1)
                .catch { error -> Log.w(TAG, "Cannot observe the update channel", error) }
                .collect { schedule() }
        }
    }

    override fun startDownload(update: AppUpdateResult.NewUpdate) {
        workManager.enqueueUniqueWork(DOWNLOAD_WORK, ExistingWorkPolicy.REPLACE, downloadRequest(update))
    }

    /** J2K's idle auto-update: downloads and installs while the device is idle, on the network the user allows. */
    fun startIdleDownload(network: NetworkType) {
        workManager.enqueueUniqueWork(DOWNLOAD_WORK, ExistingWorkPolicy.KEEP, idleDownloadRequest(network))
    }

    override fun cancelDownload() {
        workManager.cancelUniqueWork(DOWNLOAD_WORK)
    }

    /** An install the user started: the new build says it was updated. */
    override fun install(apk: File) {
        PreferenceManager.getDefaultSharedPreferences(application).edit {
            putBoolean(AppUpdateReceiver.NOTIFY_ON_INSTALL_KEY, true)
        }

        // Copying the APK into the installer takes a second or more; a second tap meanwhile changes nothing.
        if (installJob?.isActive != true) installJob = scope.launch { installQuietly(apk) }
    }

    /** J2K's idle auto-update installs without the "updated" notice. */
    fun installQuietly(apk: File) {
        if (!installer.install(apk)) AppUpdateNotifier(application).onInstallError()
    }

    private fun schedule() {
        val channel = AppUpdatePolicy.channelFor(BuildConfig.APPLICATION_ID, preferences)

        workManager.enqueueUniquePeriodicWork(CHECK_WORK, ExistingPeriodicWorkPolicy.UPDATE, checkRequest(channel))
    }

    companion object {
        private const val TAG = "AppUpdateScheduler"
        const val CHECK_WORK = "UpdateChecker"
        const val DOWNLOAD_WORK = "AppDownloadInstaller"
        private const val BACKOFF_MINUTES = 30L

        internal fun checkRequest(channel: AppUpdateChannel): PeriodicWorkRequest =
            PeriodicWorkRequestBuilder<AppUpdateCheckWorker>(
                repeatInterval = AppUpdatePolicy.checkInterval(channel).toJavaDuration(),
                flexTimeInterval = AppUpdatePolicy.checkFlex(channel).toJavaDuration(),
            ).setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_MINUTES, TimeUnit.MINUTES)
                .build()

        internal fun downloadRequest(update: AppUpdateResult.NewUpdate): OneTimeWorkRequest =
            OneTimeWorkRequestBuilder<AppUpdateDownloadWorker>()
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .setInputData(AppUpdateDownloadWorker.inputOf(update))
                .build()

        internal fun idleDownloadRequest(network: NetworkType): OneTimeWorkRequest {
            val constraints =
                Constraints
                    .Builder()
                    .setRequiredNetworkType(network)
                    .setRequiresDeviceIdle(true)
                    .build()

            return OneTimeWorkRequestBuilder<AppUpdateDownloadWorker>()
                .setConstraints(constraints)
                .setInputData(workDataOf(AppUpdateDownloadWorker.KEY_IDLE to true))
                .build()
        }
    }
}
