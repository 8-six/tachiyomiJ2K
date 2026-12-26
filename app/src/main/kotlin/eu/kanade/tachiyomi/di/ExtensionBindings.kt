package eu.kanade.tachiyomi.di

import android.app.Application
import android.content.pm.PackageManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.extension.ExtensionStartup
import eu.kanade.tachiyomi.data.extension.SourcesReady
import eu.kanade.tachiyomi.extension.AndroidExtensionPackages
import eu.kanade.tachiyomi.extension.ChildFirstPathClassLoader
import eu.kanade.tachiyomi.extension.ExtensionLoader
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.ExtensionPackage
import eu.kanade.tachiyomi.extension.ExtensionRepoClient
import eu.kanade.tachiyomi.extension.ExtensionRepoStore
import eu.kanade.tachiyomi.extension.ExtensionTrust
import eu.kanade.tachiyomi.extension.PackageChangeHandler
import eu.kanade.tachiyomi.extension.PackageChangeReceiver
import eu.kanade.tachiyomi.extension.PrivateExtensionStore
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope

@BindingContainer
@ContributesTo(AppScope::class)
object ExtensionBindings {
    @Provides
    fun provideSourcesReady(startup: ExtensionStartup): SourcesReady = SourcesReady { startup.awaitFirstLoad() }

    @Provides
    @SingleIn(AppScope::class)
    fun provideExtensionLoader(
        application: Application,
        trust: ExtensionTrust,
        preferences: Preferences,
    ): ExtensionLoader =
        ExtensionLoader(
            trust = trust,
            classLoaderFactory = { extension -> application.classLoaderOf(extension) },
            // J2K's ExtensionLoader reads show_nsfw_source, the key of the "Show NSFW sources" setting.
            isNsfwAllowed = { preferences.showNsfwSources().get() },
        )

    @Provides
    @SingleIn(AppScope::class)
    fun provideSourceRegistry(): SourceRegistry = SourceRegistry()

    @Provides
    @SingleIn(AppScope::class)
    fun provideExtensionRepoClient(
        networkHelper: NetworkHelper,
        store: ExtensionRepoStore,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): ExtensionRepoClient =
        ExtensionRepoClient(client = { networkHelper.client }, store = store, ioDispatcher = ioDispatcher)

    @Suppress("LongParameterList") // A provider takes each collaborator of the constructor it calls.
    @Provides
    @SingleIn(AppScope::class)
    fun provideExtensionManager(
        application: Application,
        packages: AndroidExtensionPackages,
        privateStore: PrivateExtensionStore,
        loader: ExtensionLoader,
        trust: ExtensionTrust,
        registry: SourceRegistry,
        repoClient: ExtensionRepoClient,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): ExtensionManager =
        ExtensionManager(
            packages = packages,
            privateStore = privateStore,
            loader = loader,
            extensionTrust = trust,
            registry = registry,
            fetchAvailable = { repoClient.findExtensions() },
            // A private copy is always the app's own. A shared one is the app's when the app was its installer.
            isInstalledByApp = { extension ->
                !extension.isShared ||
                    packages.isInstalledBy(pkgName = extension.pkgName, installerPackage = application.packageName)
            },
            ioDispatcher = ioDispatcher,
        )

    @Provides
    @SingleIn(AppScope::class)
    fun providePackageChangeReceiver(
        manager: ExtensionManager,
        @ApplicationScope scope: CoroutineScope,
    ): PackageChangeReceiver = PackageChangeReceiver(PackageChangeHandler(manager), scope)
}

// A shared package keeps its native libraries in its own directory. A private copy has none, as in J2K.
private fun Application.classLoaderOf(extension: ExtensionPackage): ClassLoader {
    val nativeLibraryDir =
        if (extension.isShared) {
            try {
                packageManager.getApplicationInfo(extension.pkgName, 0).nativeLibraryDir
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
        } else {
            null
        }

    return ChildFirstPathClassLoader(
        dexPath = extension.sourceDir,
        librarySearchPath = nativeLibraryDir,
        parent = classLoader,
    )
}
