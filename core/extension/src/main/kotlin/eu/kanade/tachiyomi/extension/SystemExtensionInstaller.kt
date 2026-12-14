package eu.kanade.tachiyomi.extension

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * Installs through a [PackageInstaller] session, so the system installs the extension for the whole device and the
 * user confirms when the system asks. [context] must be the application context.
 *
 * The result arrives as a broadcast to a receiver that lives only for one install. Its action holds a random token and
 * the intent is limited to this app.
 */
class SystemExtensionInstaller(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
    private val notifier: InstallConfirmationNotifier,
    private val confirmationTimeout: Duration = 5.minutes,
) : ExtensionInstaller {
    override suspend fun install(
        apk: File,
        extension: ExtensionPackage,
    ): InstallFailure? {
        val installer = context.packageManager.packageInstaller
        val sessionId =
            try {
                createSession(installer, extension.pkgName)
            } catch (e: IOException) {
                return InstallFailure.SystemRefused(PackageInstaller.STATUS_FAILURE, e.message)
            }

        return try {
            withContext(ioDispatcher) { write(installer, sessionId, apk) }
            commitAndAwait(installer, sessionId)
        } catch (e: IOException) {
            InstallFailure.SystemRefused(PackageInstaller.STATUS_FAILURE, e.message)
        } finally {
            notifier.cancel()

            // Abandoning a committed session is a no-op, so this only matters when the install did not finish.
            abandon(installer, sessionId)
        }
    }

    // The session is gone once the install finished, and the system then throws. There is nothing left to clean.
    private fun abandon(
        installer: PackageInstaller,
        sessionId: Int,
    ) {
        try {
            installer.abandonSession(sessionId)
        } catch (_: SecurityException) {
            return
        }
    }

    // A receiver that was already removed makes the system throw, which is the state this wants.
    private fun unregister(receiver: BroadcastReceiver) {
        try {
            context.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
            return
        }
    }

    private fun createSession(
        installer: PackageInstaller,
        pkgName: String,
    ): Int {
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)

        params.setAppPackageName(pkgName)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }

        return installer.createSession(params)
    }

    private fun write(
        installer: PackageInstaller,
        sessionId: Int,
        apk: File,
    ) {
        installer.openSession(sessionId).use { session ->
            apk.inputStream().use { input ->
                session.openWrite(apk.name, 0, apk.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
        }
    }

    private suspend fun commitAndAwait(
        installer: PackageInstaller,
        sessionId: Int,
    ): InstallFailure? =
        awaitConfirmationOrTimeout(confirmationTimeout) {
            suspendCancellableCoroutine { continuation ->
                val action = "${context.packageName}.EXTENSION_INSTALL.${UUID.randomUUID()}"

                val receiver =
                    object : BroadcastReceiver() {
                        override fun onReceive(
                            context: Context,
                            intent: Intent,
                        ) {
                            onStatus(intent) { failure ->
                                unregister(this)

                                // A second broadcast that was already queued must not resume twice.
                                if (continuation.isActive) {
                                    continuation.resume(failure)
                                }
                            }
                        }
                    }

                register(receiver, action)
                continuation.invokeOnCancellation { unregister(receiver) }

                val callback =
                    PendingIntent.getBroadcast(
                        context,
                        sessionId,
                        Intent(action).setPackage(context.packageName),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                    )

                try {
                    installer.openSession(sessionId).use { it.commit(callback.intentSender) }
                } catch (e: SecurityException) {
                    unregister(receiver)
                    continuation.resume(InstallFailure.SystemRefused(PackageInstaller.STATUS_FAILURE, e.message))
                }
            }
        }

    // A pending user action is not final: the session reports again after the user answers.
    private fun onStatus(
        intent: Intent,
        onFinal: (InstallFailure?) -> Unit,
    ) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)

        if (SystemInstallStatus.isPendingUserAction(status)) {
            val confirm = confirmationIntent(intent)

            if (confirm == null) {
                onFinal(
                    InstallFailure.SystemRefused(
                        status = PackageInstaller.STATUS_FAILURE,
                        message = "The system sent a pending install without a confirmation intent",
                    ),
                )
            } else {
                // A background activity start is dropped without an error, so the notification is the only path.
                notifier.show(confirm)
                startConfirmation(confirm)
            }
        } else {
            onFinal(SystemInstallStatus.failureOf(status, intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)))
        }
    }

    // The system can refuse a start from the background. The notification still lets the user confirm.
    private fun startConfirmation(confirm: Intent) {
        try {
            context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "The system install confirmation activity is missing", e)
        } catch (e: SecurityException) {
            Log.w(TAG, "Starting the system install confirmation was refused", e)
        }
    }

    private fun confirmationIntent(intent: Intent): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            @Suppress("DEPRECATION") // The typed overload needs API 33.
            intent.getParcelableExtra(Intent.EXTRA_INTENT)
        }

    private fun register(
        receiver: BroadcastReceiver,
        action: String,
    ) {
        val filter = IntentFilter(action)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION", "UnspecifiedRegisterReceiverFlag") // The flag needs API 33.
            context.registerReceiver(receiver, filter)
        }
    }

    private companion object {
        const val TAG = "SystemExtensionInstaller"
    }
}
