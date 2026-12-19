package eu.kanade.tachiyomi.extension.shizuku

import android.annotation.SuppressLint
import android.content.IntentSender
import android.content.pm.PackageInstaller
import android.content.res.AssetFileDescriptor
import android.os.Build
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.UserHandle
import rikka.shizuku.SystemServiceHelper
import java.io.OutputStream
import kotlin.system.exitProcess

/**
 * J2K's Shizuku user service. Shizuku runs it in a shell process, where the hidden PackageInstaller calls below are
 * allowed and the system installs without asking the user.
 *
 * Exceptions other than the few that a binder carries reach the app as a bare failure, so each step throws an
 * [IllegalStateException] with what failed. The hidden API restrictions do not apply to that shell process.
 */
@SuppressLint("PrivateApi", "DiscouragedPrivateApi")
class ShellInterface : IShellInterface.Stub() {
    override fun install(
        apk: AssetFileDescriptor,
        intentSender: IntentSender,
        installerPackageName: String,
    ) {
        try {
            val installer = packageInstaller()
            val sessionId = createSession(installer, sessionParams(installerPackageName), installerPackageName)
            val opened = installer.javaClass.getMethod("openSession", Int::class.java).invoke(installer, sessionId)
            val session = checkNotNull(opened) { "The system opened no install session" }

            write(session, apk)

            session.javaClass
                .getMethod("commit", IntentSender::class.java, Boolean::class.java)
                .invoke(session, intentSender, false)
        } catch (e: ReflectiveOperationException) {
            throw IllegalStateException("The hidden package installer call failed: ${e.cause ?: e}", e)
        }
    }

    @Suppress("ExitOutsideMain") // Shizuku calls this to end the process it started for the service.
    override fun destroy() {
        exitProcess(0)
    }

    private fun packageInstaller(): Any {
        val packageManager =
            Class
                .forName("android.content.pm.IPackageManager\$Stub")
                .getMethod("asInterface", IBinder::class.java)
                .invoke(null, SystemServiceHelper.getSystemService("package"))

        val installer =
            Class
                .forName("android.content.pm.IPackageManager")
                .getMethod("getPackageInstaller")
                .invoke(packageManager)

        return checkNotNull(installer) { "The system package installer is not available" }
    }

    private fun sessionParams(installerPackageName: String): PackageInstaller.SessionParams =
        PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            val installFlags = javaClass.getField("installFlags")

            installFlags.set(this, installFlags.getInt(this) or REPLACE_EXISTING_INSTALL_FLAG)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                setPackageSource(PackageInstaller.PACKAGE_SOURCE_STORE)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                setInstallerPackageName(installerPackageName)
            }
        }

    private fun createSession(
        installer: Any,
        params: PackageInstaller.SessionParams,
        installerPackageName: String,
    ): Int {
        val userId = UserHandle::class.java.getMethod("myUserId").invoke(null) as Int

        val paramsType = PackageInstaller.SessionParams::class.java
        val sessionId =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val create =
                    installer.javaClass.getMethod(
                        "createSession",
                        paramsType,
                        String::class.java,
                        String::class.java,
                        Int::class.java,
                    )

                create.invoke(installer, params, installerPackageName, installerPackageName, userId)
            } else {
                val create =
                    installer.javaClass.getMethod("createSession", paramsType, String::class.java, Int::class.java)

                create.invoke(installer, params, installerPackageName, userId)
            }

        return sessionId as Int
    }

    private fun write(
        session: Any,
        apk: AssetFileDescriptor,
    ) {
        val descriptor =
            session.javaClass
                .getMethod("openWrite", String::class.java, Long::class.java, Long::class.java)
                .invoke(session, "extension", 0L, apk.length) as ParcelFileDescriptor

        outputStream(descriptor).use { output ->
            apk.createInputStream().use { input -> input.copyTo(output) }
        }
    }

    // A session's write descriptor is a plain pipe only when the system uses revocable descriptors.
    @Suppress("MissingUseCall") // The caller closes the stream this returns.
    private fun outputStream(descriptor: ParcelFileDescriptor): OutputStream {
        val isRevocable =
            Class
                .forName("android.os.SystemProperties")
                .getMethod("getBoolean", String::class.java, Boolean::class.java)
                .invoke(null, "fw.revocable_fd", false) as Boolean

        return if (isRevocable) {
            ParcelFileDescriptor.AutoCloseOutputStream(descriptor)
        } else {
            Class
                .forName("android.os.FileBridge\$FileBridgeOutputStream")
                .getConstructor(ParcelFileDescriptor::class.java)
                .newInstance(descriptor) as OutputStream
        }
    }

    private companion object {
        // PackageManager.INSTALL_REPLACE_EXISTING, hidden from the SDK.
        const val REPLACE_EXISTING_INSTALL_FLAG = 0x00000002
    }
}
