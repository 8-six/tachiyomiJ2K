package eu.kanade.tachiyomi.extension

import java.io.File

/** Records the packages it was asked to install and answers with [failure]. */
class RecordingExtensionInstaller(
    private val failure: InstallFailure? = null,
) : ExtensionInstaller {
    val installed = mutableListOf<String>()

    override suspend fun install(
        apk: File,
        extension: ExtensionPackage,
    ): InstallFailure? {
        installed += extension.pkgName

        return failure
    }
}
