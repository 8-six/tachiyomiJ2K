package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Runs one extension install: download, verify, install, then trust the signers of what the app installed.
 *
 * [onInstalled] runs with the package name after the signers are trusted and before [InstallState.Installed]. The host
 * reloads the package there, because the package broadcast of a system install can arrive first and load the package
 * as untrusted, and a private install sends no broadcast at all.
 *
 * The downloaded file is deleted on every exit. The last state is [InstallState.Installed] or [InstallState.Error],
 * except when the collector is cancelled, which stops the install without a final state. An extension that is already
 * installed when the cancel arrives is still trusted and loaded.
 */
class ExtensionInstallCoordinator(
    private val downloader: InstallerDownloader,
    private val verifier: InstallerApkVerifier,
    private val installer: ExtensionInstaller,
    private val trust: ExtensionTrust,
    private val ioDispatcher: CoroutineDispatcher,
    private val onInstalled: suspend (pkgName: String) -> Unit,
) {
    fun install(extension: AvailableExtension): Flow<InstallState> =
        flow {
            emit(InstallState.Pending)

            downloader.download(pkgName = extension.pkgName, url = extension.apkUrl).collect { event ->
                when (event) {
                    is InstallerDownloadEvent.Progress -> {
                        emit(
                            InstallState
                                .Downloading(downloadedBytes = event.downloadedBytes, totalBytes = event.totalBytes),
                        )
                    }

                    is InstallerDownloadEvent.Failed -> {
                        emit(InstallState.Error(event.reason))
                    }

                    is InstallerDownloadEvent.Done -> {
                        installDownloaded(event.file, extension)
                    }
                }
            }
        }

    private suspend fun FlowCollector<InstallState>.installDownloaded(
        file: File,
        extension: AvailableExtension,
    ) {
        try {
            val verification =
                withContext(ioDispatcher) { verifier.verify(file, extension.pkgName, extension.versionCode) }

            when (verification) {
                is InstallerVerification.Rejected -> {
                    emit(InstallState.Error(verification.reason))
                }

                is InstallerVerification.Verified -> {
                    emit(InstallState.Installing)
                    emit(installAndTrust(file, verification.extension))
                }
            }
        } finally {
            withContext(NonCancellable) { deleteQuietly(file) }
        }
    }

    private suspend fun deleteQuietly(file: File) {
        withContext(ioDispatcher) { file.delete() }
    }

    private suspend fun installAndTrust(
        file: File,
        extension: ExtensionPackage,
    ): InstallState {
        val failure = installer.install(file, extension)

        return if (failure == null) {
            withContext(NonCancellable) {
                trust.isTrusted(extension, isInstalledByApp = true)
                onInstalled(extension.pkgName)
            }

            InstallState.Installed
        } else {
            InstallState.Error(failure)
        }
    }
}
