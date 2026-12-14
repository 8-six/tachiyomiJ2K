package eu.kanade.tachiyomi.di

import android.app.Application
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.extension.ExtensionInstallCoordinator
import eu.kanade.tachiyomi.extension.ExtensionInstaller
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.ExtensionPackages
import eu.kanade.tachiyomi.extension.ExtensionTrust
import eu.kanade.tachiyomi.extension.InstallConfirmationNotifier
import eu.kanade.tachiyomi.extension.InstallerApkVerifier
import eu.kanade.tachiyomi.extension.InstallerDownloader
import eu.kanade.tachiyomi.extension.PrivateExtensionInstaller
import eu.kanade.tachiyomi.extension.PrivateExtensionStore
import eu.kanade.tachiyomi.extension.SystemExtensionInstaller
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CoroutineDispatcher
import java.io.File

@BindingContainer
@ContributesTo(AppScope::class)
object ExtensionInstallBindings {
    private const val DOWNLOAD_DIRECTORY = "extension_downloads"

    @Provides
    fun provideInstallerDownloader(
        application: Application,
        networkHelper: NetworkHelper,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): InstallerDownloader =
        InstallerDownloader(
            client = { networkHelper.client },
            directory = File(application.cacheDir, DOWNLOAD_DIRECTORY),
            ioDispatcher = ioDispatcher,
        )

    @Provides
    fun provideInstallerApkVerifier(packages: ExtensionPackages): InstallerApkVerifier = InstallerApkVerifier(packages)

    @Provides
    fun provideSystemInstaller(
        application: Application,
        notifier: InstallConfirmationNotifier,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): SystemExtensionInstaller =
        SystemExtensionInstaller(
            context = application,
            ioDispatcher = ioDispatcher,
            notifier = notifier,
        )

    @Provides
    fun providePrivateInstaller(
        store: PrivateExtensionStore,
        packages: ExtensionPackages,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): PrivateExtensionInstaller = PrivateExtensionInstaller(store, packages, ioDispatcher)

    // The system installer is the J2K default. Choosing the private one needs a setting that does not exist yet.
    @Provides
    fun bindExtensionInstaller(installer: SystemExtensionInstaller): ExtensionInstaller = installer

    @Suppress("LongParameterList") // A provider takes each collaborator of the constructor it calls.
    @Provides
    @SingleIn(AppScope::class)
    fun provideInstallCoordinator(
        downloader: InstallerDownloader,
        verifier: InstallerApkVerifier,
        installer: ExtensionInstaller,
        trust: ExtensionTrust,
        manager: ExtensionManager,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): ExtensionInstallCoordinator =
        ExtensionInstallCoordinator(
            downloader = downloader,
            verifier = verifier,
            installer = installer,
            trust = trust,
            ioDispatcher = ioDispatcher,
            onInstalled = { pkgName -> manager.onPackageReplaced(pkgName) },
        )
}
