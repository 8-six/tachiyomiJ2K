package eu.kanade.tachiyomi.data.updater

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.widget.Toast
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.R
import java.io.File

/** J2K's `AppUpdateBroadcast`: the installer's outcome, and the "updated" notice once the new build runs. */
class AppUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        when (intent.action) {
            ACTION_INSTALL_STATUS -> onInstallStatus(context, intent)
            ACTION_DOWNLOAD -> onDownload(context, intent)
            Intent.ACTION_MY_PACKAGE_REPLACED -> onReplaced(context)
        }
    }

    private fun onDownload(
        context: Context,
        intent: Intent,
    ) {
        val update = AppUpdateDownloadWorker.updateOf(intent::getStringExtra) ?: return

        AppUpdateNotifier(context).cancel()
        WorkManager
            .getInstance(context)
            .enqueueUniqueWork(
                AppUpdateScheduler.DOWNLOAD_WORK,
                ExistingWorkPolicy.REPLACE,
                AppUpdateScheduler.downloadRequest(update),
            )
    }

    private fun onInstallStatus(
        context: Context,
        intent: Intent,
    ) {
        val notifier = AppUpdateNotifier(context)

        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                confirmIntent(intent)?.let { confirm -> confirmInstall(context, confirm, notifier) }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                notifier.cancel()
            }

            // The user said no; J2K leaves that without an error.
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                notifier.cancel()
            }

            else -> {
                // Should Android have refused the profile, the next try goes without it.
                AppUpdateInstaller.profileOf(File(context.cacheDir, AppUpdateDownloadWorker.APK_PATH)).delete()
                prefs(context).edit { remove(NOTIFY_ON_INSTALL_KEY) }
                notifier.onInstallError()
                // As in J2K: the notification alone goes unseen where the user turned notifications off.
                Toast.makeText(context, R.string.app_update_install_error, Toast.LENGTH_LONG).show()
            }
        }
    }

    // As in J2K the system's question opens at once. Android drops that start while the app is in the background, so a
    // notification leads to the question too; the installer's answer removes it.
    private fun confirmInstall(
        context: Context,
        confirm: Intent,
        notifier: AppUpdateNotifier,
    ) {
        notifier.onInstallReady(confirm)
        context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // The old process is gone by now, so the flag lives in preferences.
    private fun onReplaced(context: Context) {
        val prefs = prefs(context)

        if (prefs.getBoolean(NOTIFY_ON_INSTALL_KEY, false)) {
            prefs.edit { remove(NOTIFY_ON_INSTALL_KEY) }
            AppUpdateNotifier(context).onInstallFinished(BuildConfig.VERSION_NAME)
        }
    }

    private fun confirmIntent(intent: Intent): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            @Suppress("DEPRECATION") // The typed overload needs API 33.
            intent.getParcelableExtra(Intent.EXTRA_INTENT)
        }

    private fun prefs(context: Context) = PreferenceManager.getDefaultSharedPreferences(context)

    companion object {
        const val ACTION_INSTALL_STATUS = "${BuildConfig.APPLICATION_ID}.APP_UPDATE_INSTALL_STATUS"

        const val ACTION_DOWNLOAD = "${BuildConfig.APPLICATION_ID}.APP_UPDATE_DOWNLOAD"

        /** J2K's key: set while an update the user started installs, so the new build says it was updated. */
        const val NOTIFY_ON_INSTALL_KEY = "notify_on_install_complete"
    }
}
