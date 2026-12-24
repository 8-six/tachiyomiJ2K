package eu.kanade.tachiyomi.data.updater

import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import dev.zacsweers.metro.Inject
import java.io.File
import java.io.IOException

/**
 * Hands a downloaded update to the system's PackageInstaller, as J2K's `AppDownloadInstallJob.startInstalling`.
 * [AppUpdateReceiver] gets the outcome.
 */
@Inject
class AppUpdateInstaller(
    private val application: Application,
) {
    /** False when the session could not be opened or written; the APK is kept for a retry. */
    fun install(apk: File): Boolean {
        val installer = application.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)

        // Android 12 updates an app that installed itself without asking again.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }

        return try {
            val sessionId = installer.createSession(params)

            installer.openSession(sessionId).use { session ->
                session.write(file = apk, name = SESSION_APK)

                // With the profile Android compiles the app as it installs it; without it, not until the phone rests.
                profileOf(apk)
                    .takeIf { profile -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && profile.exists() }
                    ?.let { profile -> session.write(file = profile, name = SESSION_PROFILE) }

                session.commit(statusReceiver().intentSender)
            }

            true
        } catch (e: IOException) {
            Log.w(TAG, "Cannot write the update to the installer", e)
            false
        } catch (e: SecurityException) {
            Log.w(TAG, "The installer refused the update", e)
            false
        }
    }

    private fun PackageInstaller.Session.write(
        file: File,
        name: String,
    ) {
        file.inputStream().use { input ->
            openWrite(name, 0, file.length()).use { output -> input.copyTo(output) }
        }
    }

    // Mutable: the installer adds the status and the confirm intent to it.
    private fun statusReceiver(): PendingIntent =
        PendingIntent.getBroadcast(
            application,
            REQUEST_STATUS,
            Intent(application, AppUpdateReceiver::class.java).setAction(AppUpdateReceiver.ACTION_INSTALL_STATUS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )

    companion object {
        private const val TAG = "AppUpdateInstaller"
        private const val REQUEST_STATUS = 5010

        // The installer pairs a profile with the APK of the same name.
        private const val SESSION_APK = "base.apk"
        private const val SESSION_PROFILE = "base.dm"

        /** Where the compile profile of [apk] is kept. */
        fun profileOf(apk: File): File = File(apk.parentFile, "${apk.nameWithoutExtension}.dm")
    }
}
