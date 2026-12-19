package eu.kanade.tachiyomi.extension

import java.io.File

/**
 * Installs through Shizuku, which needs no confirmation from the user. When Shizuku is missing, stopped or refused, the
 * install goes to [fallback], the package installer, and [onFallback] gets the reason so the user learns why a prompt
 * appears.
 */
class ShizukuExtensionInstaller(
    private val shizuku: ShizukuBridge,
    private val fallback: ExtensionInstaller,
    private val onFallback: suspend (ShizukuFallback) -> Unit,
) : ExtensionInstaller {
    override suspend fun install(
        apk: File,
        extension: ExtensionPackage,
    ): InstallFailure? {
        val reason = unavailableReason()

        if (reason == null) {
            return shizuku.install(apk)
        }

        onFallback(reason)

        return fallback.install(apk, extension)
    }

    private suspend fun unavailableReason(): ShizukuFallback? =
        when (shizuku.availability()) {
            ShizukuAvailability.NOT_INSTALLED -> {
                ShizukuFallback.NOT_INSTALLED
            }

            ShizukuAvailability.NOT_RUNNING -> {
                ShizukuFallback.NOT_RUNNING
            }

            ShizukuAvailability.PERMISSION_NEEDED -> {
                if (shizuku.requestPermission()) null else ShizukuFallback.PERMISSION_DENIED
            }

            ShizukuAvailability.READY -> {
                null
            }
        }
}
