package eu.kanade.tachiyomi.extension

import java.io.File

/** Puts a verified extension APK where the loader finds it. */
interface ExtensionInstaller {
    /** Null when [apk] is installed, else the reason it is not. Cancelling the caller abandons the install. */
    suspend fun install(
        apk: File,
        extension: ExtensionPackage,
    ): InstallFailure?
}
