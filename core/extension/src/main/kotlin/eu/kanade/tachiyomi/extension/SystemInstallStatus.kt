package eu.kanade.tachiyomi.extension

import android.content.pm.PackageInstaller

internal object SystemInstallStatus {
    /** The failure for a final [status] of a PackageInstaller session, or null for success. */
    fun failureOf(
        status: Int,
        message: String?,
    ): InstallFailure? =
        if (status == PackageInstaller.STATUS_SUCCESS) null else InstallFailure.SystemRefused(status, message)

    /** True when the system waits for the user: the install is not over. */
    fun isPendingUserAction(status: Int): Boolean = status == PackageInstaller.STATUS_PENDING_USER_ACTION
}
