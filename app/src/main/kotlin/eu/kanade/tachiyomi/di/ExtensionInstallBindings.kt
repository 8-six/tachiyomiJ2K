package eu.kanade.tachiyomi.di

import android.app.Application
import android.net.ConnectivityManager
import android.os.Build
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.work.WorkManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.extension.AndroidExtensionPackages
import eu.kanade.tachiyomi.extension.AndroidShizukuBridge
import eu.kanade.tachiyomi.extension.ExtensionAutoUpdateMode
import eu.kanade.tachiyomi.extension.ExtensionInstallCoordinator
import eu.kanade.tachiyomi.extension.ExtensionInstaller
import eu.kanade.tachiyomi.extension.ExtensionInstallerMode
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.ExtensionPackages
import eu.kanade.tachiyomi.extension.ExtensionTrust
import eu.kanade.tachiyomi.extension.InstallConfirmationNotifier
import eu.kanade.tachiyomi.extension.InstallState
import eu.kanade.tachiyomi.extension.InstallerApkVerifier
import eu.kanade.tachiyomi.extension.InstallerDownloader
import eu.kanade.tachiyomi.extension.PreferredExtensionInstaller
import eu.kanade.tachiyomi.extension.PrivateExtensionInstaller
import eu.kanade.tachiyomi.extension.PrivateExtensionStore
import eu.kanade.tachiyomi.extension.SequentialExtensionInstaller
import eu.kanade.tachiyomi.extension.ShizukuAvailability
import eu.kanade.tachiyomi.extension.ShizukuExtensionInstaller
import eu.kanade.tachiyomi.extension.ShizukuFallback
import eu.kanade.tachiyomi.extension.SystemExtensionInstaller
import eu.kanade.tachiyomi.extension.update.AppExtensionAutoInstaller
import eu.kanade.tachiyomi.extension.update.ExtensionAutoInstaller
import eu.kanade.tachiyomi.extension.update.scheduleUnmeteredUpdateCheck
import eu.kanade.tachiyomi.feature.settings.state.ShizukuInstallCheck
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.withContext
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

    // One instance, so the confirmations of the whole app take turns.
    @Provides
    @SingleIn(AppScope::class)
    fun provideSystemInstaller(
        application: Application,
        notifier: InstallConfirmationNotifier,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): SequentialExtensionInstaller =
        SequentialExtensionInstaller(
            SystemExtensionInstaller(
                context = application,
                ioDispatcher = ioDispatcher,
                notifier = notifier,
            ),
        )

    @Provides
    fun providePrivateInstaller(
        store: PrivateExtensionStore,
        packages: ExtensionPackages,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): PrivateExtensionInstaller = PrivateExtensionInstaller(store, packages, ioDispatcher)

    // One bridge, so its lock keeps Shizuku installs one at a time across the app.
    @Provides
    @SingleIn(AppScope::class)
    fun provideShizukuBridge(
        application: Application,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): AndroidShizukuBridge = AndroidShizukuBridge(context = application, ioDispatcher = ioDispatcher)

    @Provides
    fun provideShizukuInstallCheck(bridge: AndroidShizukuBridge): ShizukuInstallCheck =
        ShizukuInstallCheck { bridge.availability() != ShizukuAvailability.NOT_INSTALLED }

    // J2K tells why with a toast; here the install still goes on, through the package installer.
    @Provides
    fun provideShizukuInstaller(
        application: Application,
        bridge: AndroidShizukuBridge,
        system: SequentialExtensionInstaller,
        @MainDispatcher mainDispatcher: CoroutineDispatcher,
    ): ShizukuExtensionInstaller =
        ShizukuExtensionInstaller(
            shizuku = bridge,
            fallback = system,
            onFallback = { reason ->
                withContext(mainDispatcher) {
                    Toast.makeText(application, reason.message(), Toast.LENGTH_LONG).show()
                }
            },
        )

    @Suppress("LongParameterList") // A provider takes each collaborator of the constructor it calls.
    @Provides
    fun bindExtensionInstaller(
        preferences: Preferences,
        system: SequentialExtensionInstaller,
        shizuku: ShizukuExtensionInstaller,
        private: PrivateExtensionInstaller,
        store: PrivateExtensionStore,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): ExtensionInstaller =
        PreferredExtensionInstaller(
            mode = { ExtensionInstallerMode.fromValue(preferences.extensionInstaller().get()) },
            system = system,
            shizuku = shizuku,
            private = private,
            isPrivatelyInstalled = { pkgName -> withContext(ioDispatcher) { store.file(pkgName).isFile } },
        )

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

    // J2K's ExtensionUpdateJob checks: canAutoInstallUpdates(checkIfShizukuIsRunning = true) and the packages the
    // app installed, which are the only ones an update can replace without a prompt.
    @Suppress("LongParameterList") // A provider takes each collaborator of the constructor it calls.
    @Provides
    fun provideExtensionAutoInstaller(
        application: Application,
        preferences: Preferences,
        packages: AndroidExtensionPackages,
        manager: ExtensionManager,
        bridge: AndroidShizukuBridge,
        coordinator: ExtensionInstallCoordinator,
    ): ExtensionAutoInstaller {
        val installer = { ExtensionInstallerMode.fromValue(preferences.extensionInstaller().get()) }
        val isShizukuReady = { bridge.availability() == ShizukuAvailability.READY }
        val isAndroid12 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

        return AppExtensionAutoInstaller(
            mode = { ExtensionAutoUpdateMode.fromValue(preferences.autoUpdateExtensions().get()) },
            canInstallSilently = {
                when (installer()) {
                    ExtensionInstallerMode.PACKAGE_INSTALLER -> isAndroid12
                    ExtensionInstallerMode.SHIZUKU -> isAndroid12 || isShizukuReady()
                    ExtensionInstallerMode.PRIVATE -> true
                }
            },
            isMetered = {
                application.getSystemService(ConnectivityManager::class.java)?.isActiveNetworkMetered != false
            },
            canUpdate = { pkgName ->
                val installed = manager.installed.value.firstOrNull { extension -> extension.pkgName == pkgName }

                when {
                    installer() == ExtensionInstallerMode.SHIZUKU -> isShizukuReady()
                    installed == null -> false
                    !installed.isShared -> true
                    else -> isAndroid12 && packages.isInstalledBy(pkgName, installerPackage = application.packageName)
                }
            },
            install = { extension -> coordinator.install(extension).lastOrNull() == InstallState.Installed },
            retryWhenUnmetered = { scheduleUnmeteredUpdateCheck(WorkManager.getInstance(application)) },
        )
    }
}

@StringRes
private fun ShizukuFallback.message(): Int =
    when (this) {
        ShizukuFallback.NOT_INSTALLED -> R.string.ext_installer_shizuku_fallback_not_installed
        ShizukuFallback.NOT_RUNNING -> R.string.ext_installer_shizuku_fallback_not_running
        ShizukuFallback.PERMISSION_DENIED -> R.string.ext_installer_shizuku_fallback_denied
    }
