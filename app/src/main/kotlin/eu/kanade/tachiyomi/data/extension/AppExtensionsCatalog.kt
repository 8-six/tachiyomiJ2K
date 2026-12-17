package eu.kanade.tachiyomi.data.extension

import android.app.Application
import android.content.pm.PackageManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.extension.ExtensionInstallCoordinator
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.InstallState
import eu.kanade.tachiyomi.extension.newestPerPackage
import eu.kanade.tachiyomi.extension.novel.NovelPluginEntry
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsCatalog
import eu.kanade.tachiyomi.feature.extensions.state.InstallStep
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/**
 * The extension list over the extension manager, its install coordinator and the LNReader plugins. Plugin ids carry
 * the [PLUGIN_PREFIX] so they never meet a package name.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AppExtensionsCatalog(
    private val application: Application,
    private val manager: ExtensionManager,
    private val coordinator: ExtensionInstallCoordinator,
    private val plugins: NovelPluginManager,
    private val preferences: Preferences,
    @IoDispatcher ioDispatcher: CoroutineDispatcher,
) : ExtensionsCatalog {
    private val pluginIndex = MutableStateFlow(emptyList<NovelPluginEntry>())

    override val extensions: Flow<List<ExtensionInfo>> =
        combine(
            flow = manager.installed,
            flow2 = manager.untrusted,
            flow3 = manager.available,
            flow4 = manager.statuses,
        ) { installed, untrusted, available, statuses ->
            ExtensionCatalogMapper.extensions(
                installed = installed,
                untrusted = untrusted,
                available = available,
                statuses = statuses,
                times = ::packageTimes,
            )
        }.combine(combine(plugins.installed, pluginIndex, ExtensionCatalogMapper::plugins)) { apks, novels ->
            apks + novels
        }.flowOn(ioDispatcher)

    override fun install(id: String): Flow<InstallStep> {
        val pluginId = id.removePrefix(PLUGIN_PREFIX)
        val extension =
            manager.available.value
                .newestPerPackage()
                .firstOrNull { available -> available.pkgName == id }

        return when {
            pluginId != id -> installPlugin(pluginId)
            extension != null -> coordinator.install(extension).map { state -> state.toStep() }
            else -> flowOf(InstallStep.ERROR)
        }
    }

    override suspend fun trust(id: String) {
        manager.trust(id)
    }

    // The extension repositories and every plugin repository at once; the count is the repositories that failed.
    override suspend fun refresh(): Int =
        coroutineScope {
            val apks = async { manager.refreshAvailable().size }
            val novels =
                preferences
                    .novelPluginRepos()
                    .get()
                    .map { url -> async { plugins.fetchIndex(url) } }
                    .awaitAll()

            pluginIndex.value = novels.flatMap { result -> result.getOrDefault(emptyList()) }
            apks.await() + novels.count { result -> result.isFailure }
        }

    private fun installPlugin(pluginId: String): Flow<InstallStep> =
        flow {
            val entry = pluginIndex.value.firstOrNull { entry -> entry.id == pluginId }

            if (entry != null) {
                emit(InstallStep.DOWNLOADING)
                emit(if (plugins.install(entry).isSuccess) InstallStep.INSTALLED else InstallStep.ERROR)
            } else {
                emit(InstallStep.ERROR)
            }
        }

    // A private copy is no package of the system, so it has no install or update time to sort by.
    private fun packageTimes(pkgName: String): PackageTimes =
        try {
            val info = application.packageManager.getPackageInfo(pkgName, 0)

            PackageTimes(installedAt = info.firstInstallTime, updatedAt = info.lastUpdateTime)
        } catch (_: PackageManager.NameNotFoundException) {
            PackageTimes()
        }

    companion object {
        const val PLUGIN_PREFIX = "lnreader:"
    }
}

private fun InstallState.toStep(): InstallStep =
    when (this) {
        InstallState.Pending -> InstallStep.PENDING
        is InstallState.Downloading -> InstallStep.DOWNLOADING
        InstallState.Installing -> InstallStep.INSTALLING
        InstallState.Installed -> InstallStep.INSTALLED
        is InstallState.Error -> InstallStep.ERROR
    }
