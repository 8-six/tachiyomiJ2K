package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.logging.Level
import java.util.logging.Logger

/**
 * The state of installed, untrusted, failed and available extensions, and the sources of the installed ones in [registry].
 *
 * One mutex serializes every change, so two package broadcasts or a broadcast and a refresh never interleave. A
 * package is read when its change runs, so the last change always sees the final state of the device.
 *
 * [fetchAvailable] reads the repositories ([ExtensionRepoClient.findExtensions] in the app). [isInstalledByApp] tells
 * whether the app installed the package, which makes its signer known. [ioDispatcher] runs package reads and
 * extension loading.
 */
@Suppress("LongParameterList", "TooManyFunctions") // Collaborators replace in tests; state and recovery share the lock.
class ExtensionManager(
    private val packages: ExtensionPackages,
    private val privateStore: PrivateExtensionStore,
    private val loader: ExtensionLoader,
    private val extensionTrust: ExtensionTrust,
    private val registry: SourceRegistry,
    private val fetchAvailable: suspend () -> RepoFetchResult,
    private val isInstalledByApp: (ExtensionPackage) -> Boolean,
    private val ioDispatcher: CoroutineDispatcher,
) : PackageChangeListener {
    private val lock = Mutex()
    private val logger = Logger.getLogger(ExtensionManager::class.java.name)

    // Only read or written while holding [lock].
    private val installedByPackage = mutableMapOf<String, LoadedExtension>()
    private val untrustedByPackage = mutableMapOf<String, UntrustedExtension>()
    private val failedByPackage = mutableMapOf<String, FailedExtension>()
    private var availableExtensions = emptyList<AvailableExtension>()

    private val _installed = MutableStateFlow(emptyList<LoadedExtension>())
    private val _untrusted = MutableStateFlow(emptyList<UntrustedExtension>())
    private val _available = MutableStateFlow(emptyList<AvailableExtension>())
    private val _failed = MutableStateFlow(emptyList<FailedExtension>())
    private val _statuses = MutableStateFlow(emptyMap<String, ExtensionStatus>())

    val installed: StateFlow<List<LoadedExtension>> = _installed.asStateFlow()
    val untrusted: StateFlow<List<UntrustedExtension>> = _untrusted.asStateFlow()
    val available: StateFlow<List<AvailableExtension>> = _available.asStateFlow()

    /** Installed extensions that could not load, but for those the NSFW setting keeps out on purpose. */
    val failed: StateFlow<List<FailedExtension>> = _failed.asStateFlow()
    val statuses: StateFlow<Map<String, ExtensionStatus>> = _statuses.asStateFlow()

    /** Loads every installed extension again. Extensions that are gone leave the state and the registry. */
    suspend fun reloadInstalled() {
        lock.withLock {
            val results = loadAll { packages.all() }
            val present = results.mapTo(mutableSetOf()) { (result, _) -> result.pkgName }

            for (gone in installedByPackage.keys + untrustedByPackage.keys + failedByPackage.keys - present) {
                apply(gone, result = null)
            }

            applyAll(results)
            publish()
        }
    }

    /**
     * Reads the repositories and returns the ones that failed. A repository that fails keeps the entries it gave last
     * time, and when every repository fails the old list stays, so a lost connection does not mark every extension
     * obsolete.
     */
    suspend fun refreshAvailable(): List<RepoFailure> {
        // Outside the lock: the network is slow and must not hold back package changes.
        val fetched = fetchAvailable()
        val failedUrls = fetched.failures.mapTo(mutableSetOf()) { it.indexUrl }

        lock.withLock {
            val kept = availableExtensions.filter { entry -> failedUrls.any { entry.isFrom(it) } }

            availableExtensions = fetched.extensions + kept

            publish()
        }

        return fetched.failures
    }

    /**
     * Trusts the signers of the installed [pkgName] and loads it, then the other packages that waited for the same
     * signers. Does nothing when the package is gone.
     */
    suspend fun trust(pkgName: String) {
        lock.withLock {
            val extension = withContext(ioDispatcher) { packages.find(pkgName) }

            if (extension != null) {
                extensionTrust.trust(extension)
            }

            reloadLocked(pkgName)

            val waiting = untrustedByPackage.keys.toList()

            if (extension != null && waiting.isNotEmpty()) {
                applyAll(loadAll { waiting.mapNotNull(packages::find) })
                publish()
            }
        }
    }

    /**
     * Deletes the private copy of [pkgName] and loads what is left: a shared package of the same name, or nothing.
     * False when there was no private copy to delete. A shared package is removed by Android, not here.
     */
    suspend fun uninstallPrivate(pkgName: String): Boolean =
        lock.withLock {
            val isRemoved = withContext(ioDispatcher) { privateStore.uninstall(pkgName) }

            reloadLocked(pkgName)
            isRemoved
        }

    override suspend fun onPackageAdded(pkgName: String) {
        reload(pkgName)
    }

    override suspend fun onPackageReplaced(pkgName: String) {
        reload(pkgName)
    }

    // A shared package can leave while a private copy of the same name stays, so a removal is also a reload.
    override suspend fun onPackageRemoved(pkgName: String) {
        reload(pkgName)
    }

    private suspend fun reload(pkgName: String) {
        lock.withLock { reloadLocked(pkgName) }
    }

    private suspend fun reloadLocked(pkgName: String) {
        val result =
            withContext(ioDispatcher) {
                privateStore.recoverInterruptedRollbacks()

                packages.find(pkgName)?.let { extension -> described(loadWithRecovery(extension)) }
            }

        apply(pkgName = pkgName, result = result?.first, failed = result?.second)
        publish()
    }

    private suspend fun loadAll(
        read: () -> List<ExtensionPackage>,
    ): List<Pair<ExtensionLoadResult, FailedExtension?>> =
        withContext(ioDispatcher) {
            privateStore.recoverInterruptedRollbacks()

            loader.loadAll(read(), isInstalledByApp, ioDispatcher).map { result ->
                described(if (result is ExtensionLoadResult.Failed) recoverFailedLoad(result) else result)
            }
        }

    private fun loadWithRecovery(extension: ExtensionPackage): ExtensionLoadResult {
        val result = loader.load(extension, isInstalledByApp = isInstalledByApp(extension))

        return if (result is ExtensionLoadResult.Failed) recoverFailedLoad(result) else result
    }

    // A private update keeps the previous copy as .prev, so a failed load can restore it and try once more.
    private fun recoverFailedLoad(failed: ExtensionLoadResult.Failed): ExtensionLoadResult =
        if (ExtensionLoadRecovery.decide(failed.failure, privateStore.hasPrevious(failed.pkgName)) !=
            ExtensionRecoveryAction.KeepPreviousVersion ||
            !privateStore.rollback(failed.pkgName)
        ) {
            failed
        } else {
            packages
                .find(failed.pkgName)
                ?.let { restored -> loader.load(restored, isInstalledByApp = isInstalledByApp(restored)) }
                ?: failed
        }

    // What to show of a failed load, read from the package that stayed after any rollback.
    private fun described(result: ExtensionLoadResult): Pair<ExtensionLoadResult, FailedExtension?> {
        val failure = (result as? ExtensionLoadResult.Failed)?.failure
        val isSilent =
            failure == null ||
                ExtensionLoadRecovery.decide(failure, hasPreviousVersion = false) == ExtensionRecoveryAction.Ignore
        val failed =
            packages
                .takeUnless { isSilent }
                ?.find(result.pkgName)
                ?.let { extension ->
                    FailedExtension(
                        name = extension.name,
                        pkgName = extension.pkgName,
                        versionName = extension.versionName.orEmpty(),
                        versionCode = extension.versionCode,
                        libVersion = libVersionOf(extension),
                        isNsfw = extension.metadata.isNsfw,
                        failure = checkNotNull(failure),
                    )
                }

        return result to failed
    }

    private fun libVersionOf(extension: ExtensionPackage): Double? =
        extension.versionName?.let(ExtensionLoader::libVersionOf)

    private fun applyAll(results: List<Pair<ExtensionLoadResult, FailedExtension?>>) {
        for ((result, failure) in results) {
            apply(pkgName = result.pkgName, result = result, failed = failure)
        }
    }

    // A null result is a package that is gone or is not an extension. A failed load leaves nothing runnable either.
    private fun apply(
        pkgName: String,
        result: ExtensionLoadResult?,
        failed: FailedExtension? = null,
    ) {
        val loaded = (result as? ExtensionLoadResult.Loaded)?.extension
        val untrusted = (result as? ExtensionLoadResult.Untrusted)?.extension

        // The list says only in short why it failed, so the log keeps the cause.
        if (result is ExtensionLoadResult.Failed) {
            val cause = (result.failure as? LoadFailure.SourceClassFailed)?.cause

            logger.log(Level.WARNING, "Loading $pkgName failed: ${result.failure}", cause)
        }

        installedByPackage.putOrRemove(pkgName, loaded)
        untrustedByPackage.putOrRemove(pkgName, untrusted)
        failedByPackage.putOrRemove(pkgName, failed)

        if (loaded == null) {
            registry.remove(pkgName)
        } else {
            registry.replace(pkgName, loaded.sources)
        }
    }

    private fun <T> MutableMap<String, T>.putOrRemove(
        key: String,
        value: T?,
    ) {
        if (value == null) remove(key) else put(key, value)
    }

    private fun publish() {
        val loaded = installedByPackage.values.sortedBy { it.name.lowercase() }

        _installed.value = loaded
        _untrusted.value = untrustedByPackage.values.sortedBy { it.name.lowercase() }
        _available.value = availableExtensions
        _failed.value = failedByPackage.values.sortedBy { it.name.lowercase() }
        _statuses.value = statusesOf(loaded, availableExtensions)
    }
}

// A legacy entry keeps the base URL of its repository, while the failure names the index file.
private fun AvailableExtension.isFrom(failedUrl: String): Boolean =
    repoUrl == failedUrl || failedUrl.removeSuffix(ExtensionIndexParser.LEGACY_INDEX_FILENAME) == repoUrl
