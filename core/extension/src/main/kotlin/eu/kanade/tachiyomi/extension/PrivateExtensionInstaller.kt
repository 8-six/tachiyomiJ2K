package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Installs into [PrivateExtensionStore]. The store checks the signer and the version against the installed one. A
 * cancel waits for the file move, so the caller always learns that the copy is in place.
 */
class PrivateExtensionInstaller(
    private val store: PrivateExtensionStore,
    private val packages: ExtensionPackages,
    private val ioDispatcher: CoroutineDispatcher,
) : ExtensionInstaller {
    override suspend fun install(
        apk: File,
        extension: ExtensionPackage,
    ): InstallFailure? =
        when (val result = withContext(NonCancellable + ioDispatcher) { store.install(apk, packages) }) {
            is PrivateInstallResult.Installed -> null
            is PrivateInstallResult.Rejected -> InstallFailure.Rejected(result.reason)
        }
}
