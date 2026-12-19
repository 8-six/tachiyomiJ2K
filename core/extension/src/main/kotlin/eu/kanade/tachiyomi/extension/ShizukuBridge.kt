package eu.kanade.tachiyomi.extension

import java.io.File

/** The calls into Shizuku that [ShizukuExtensionInstaller] makes, so tests can stand in for the binder. */
interface ShizukuBridge {
    fun availability(): ShizukuAvailability

    /** Asks the user to let this app use Shizuku. True when they allowed it. */
    suspend fun requestPermission(): Boolean

    /** Installs [apk] through the Shizuku user service. Null when it is installed, else the reason it is not. */
    suspend fun install(apk: File): InstallFailure?
}
