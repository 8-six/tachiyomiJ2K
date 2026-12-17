package eu.kanade.tachiyomi.extension

import java.io.File

/** Stands in for the Shizuku binder. Tests set [availability] and the user's answer to the permission request. */
class FakeShizukuBridge(
    var availability: ShizukuAvailability = ShizukuAvailability.READY,
    private val isPermissionGranted: Boolean = true,
    private val installFailure: InstallFailure? = null,
) : ShizukuBridge {
    val installed = mutableListOf<String>()
    var permissionRequests = 0
        private set

    override fun availability(): ShizukuAvailability = availability

    override suspend fun requestPermission(): Boolean {
        permissionRequests++

        if (isPermissionGranted) {
            availability = ShizukuAvailability.READY
        }

        return isPermissionGranted
    }

    override suspend fun install(apk: File): InstallFailure? {
        installed += apk.name

        return installFailure
    }
}
