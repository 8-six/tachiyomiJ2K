package eu.kanade.tachiyomi.extension

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.res.AssetFileDescriptor
import android.os.Build
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.RemoteException
import android.util.Log
import eu.kanade.tachiyomi.extension.shizuku.IShellInterface
import eu.kanade.tachiyomi.extension.shizuku.ShellInterface
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import rikka.sui.Sui
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * Talks to Shizuku, or to Sui, and runs J2K's user service to install. [context] must be the application context.
 *
 * Installs run one at a time, as in J2K's queue: each binds the user service, installs and removes the service again.
 */
class AndroidShizukuBridge(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
    private val timeout: Duration = 2.minutes,
) : ShizukuBridge {
    private val mutex = Mutex()

    // Sui answers through the same binder, but only after this call. It returns whether Sui is there.
    private val isSui by lazy { Sui.init(context.packageName) }

    private val serviceArgs by lazy {
        Shizuku
            .UserServiceArgs(ComponentName(context, ShellInterface::class.java))
            .tag(SERVICE_TAG)
            .processNameSuffix(SERVICE_TAG)
            .debuggable(context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
            .daemon(false)
            .version(SERVICE_VERSION)
    }

    override fun availability(): ShizukuAvailability =
        when {
            isSui || Shizuku.pingBinder() -> {
                if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                    ShizukuAvailability.READY
                } else {
                    ShizukuAvailability.PERMISSION_NEEDED
                }
            }

            isShizukuInstalled() -> {
                ShizukuAvailability.NOT_RUNNING
            }

            else -> {
                ShizukuAvailability.NOT_INSTALLED
            }
        }

    override suspend fun requestPermission(): Boolean {
        // Shizuku shows no dialog once the user denied for good; the request would never be answered.
        if (Shizuku.shouldShowRequestPermissionRationale()) {
            return false
        }

        return withTimeoutOrNull(timeout) { awaitPermission() } ?: false
    }

    override suspend fun install(apk: File): InstallFailure? =
        mutex.withLock {
            val connection = ShellConnection()

            try {
                val shell = withTimeoutOrNull(timeout) { connection.bind() }

                if (shell == null) {
                    failure("The Shizuku service did not start")
                } else {
                    installWith(shell, apk)
                }
            } finally {
                connection.unbind()
            }
        }

    private suspend fun awaitPermission(): Boolean =
        suspendCancellableCoroutine { continuation ->
            val listener =
                object : Shizuku.OnRequestPermissionResultListener {
                    override fun onRequestPermissionResult(
                        requestCode: Int,
                        grantResult: Int,
                    ) {
                        if (requestCode == PERMISSION_REQUEST_CODE) {
                            Shizuku.removeRequestPermissionResultListener(this)

                            if (continuation.isActive) {
                                continuation.resume(grantResult == PackageManager.PERMISSION_GRANTED)
                            }
                        }
                    }
                }

            Shizuku.addRequestPermissionResultListener(listener)
            continuation.invokeOnCancellation { Shizuku.removeRequestPermissionResultListener(listener) }
            Shizuku.requestPermission(PERMISSION_REQUEST_CODE)
        }

    private suspend fun installWith(
        shell: IShellInterface,
        apk: File,
    ): InstallFailure? {
        val action = "${context.packageName}.SHIZUKU_INSTALL.${UUID.randomUUID()}"
        val result = CompletableDeferred<Intent>()
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context,
                    intent: Intent,
                ) {
                    result.complete(intent)
                }
            }

        register(receiver, action)

        return try {
            val callback =
                PendingIntent.getBroadcast(
                    context,
                    0,
                    Intent(action).setPackage(context.packageName),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                )
            val sent = withContext(ioDispatcher) { send(shell, apk, callback) }

            sent ?: awaitStatus(result)
        } finally {
            context.unregisterReceiver(receiver)
        }
    }

    // Null when the service took the APK, else why it did not.
    private fun send(
        shell: IShellInterface,
        apk: File,
        callback: PendingIntent,
    ): InstallFailure? =
        try {
            AssetFileDescriptor(
                ParcelFileDescriptor.open(apk, ParcelFileDescriptor.MODE_READ_ONLY),
                0,
                apk.length(),
            ).use { descriptor -> shell.install(descriptor, callback.intentSender, context.packageName) }

            null
        } catch (e: IOException) {
            failure(e.message)
        } catch (e: RemoteException) {
            failure(e.message)
        } catch (e: IllegalStateException) {
            failure(e.message)
        } catch (e: SecurityException) {
            failure(e.message)
        }

    private suspend fun awaitStatus(result: CompletableDeferred<Intent>): InstallFailure? {
        val intent = withTimeoutOrNull(timeout) { result.await() } ?: return failure("Shizuku sent no install result")
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)

        return SystemInstallStatus.failureOf(status, intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
    }

    private fun register(
        receiver: BroadcastReceiver,
        action: String,
    ) {
        val filter = IntentFilter(action)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag") // The flag needs API 33.
            context.registerReceiver(receiver, filter)
        }
    }

    private fun isShizukuInstalled(): Boolean =
        try {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }

    private fun failure(message: String?): InstallFailure =
        InstallFailure.SystemRefused(status = PackageInstaller.STATUS_FAILURE, message = message)

    private inner class ShellConnection : ServiceConnection {
        private var connected: ((IShellInterface?) -> Unit)? = null

        suspend fun bind(): IShellInterface? =
            suspendCancellableCoroutine { continuation ->
                connected = { shell -> if (continuation.isActive) continuation.resume(shell) }
                Shizuku.bindUserService(serviceArgs, this)
            }

        // The binder can be gone already when Shizuku stopped; there is then nothing to remove.
        fun unbind() {
            if (Shizuku.pingBinder()) {
                try {
                    Shizuku.unbindUserService(serviceArgs, this, true)
                } catch (e: IllegalStateException) {
                    Log.w(TAG, "The Shizuku user service could not be removed", e)
                }
            }
        }

        override fun onServiceConnected(
            name: ComponentName?,
            service: IBinder?,
        ) {
            val shell = service?.takeIf { it.pingBinder() }?.let { IShellInterface.Stub.asInterface(it) }

            connected?.invoke(shell)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            connected?.invoke(null)
        }
    }

    private companion object {
        const val TAG = "AndroidShizukuBridge"
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        const val SERVICE_TAG = "shizuku_service"
        const val SERVICE_VERSION = 1
        const val PERMISSION_REQUEST_CODE = 14_045
    }
}
