package eu.kanade.tachiyomi.data.extension

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.extension.ExtensionInstallCoordinator
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.InstallState
import eu.kanade.tachiyomi.extension.newestPerPackage
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsCatalog
import eu.kanade.tachiyomi.feature.extensions.state.InstallStep
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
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
@Suppress("LongParameterList", "TooManyFunctions") // The two managers behind one list, and its running installs.
class AppExtensionsCatalog(
    private val application: Application,
    private val manager: ExtensionManager,
    private val coordinator: ExtensionInstallCoordinator,
    private val plugins: NovelPluginManager,
    private val reader: RepoReader,
    @IoDispatcher ioDispatcher: CoroutineDispatcher,
    @ApplicationScope scope: CoroutineScope,
) : ExtensionsCatalog {
    private val running = RunningInstalls(scope)

    override val extensions: Flow<List<ExtensionInfo>> =
        combine(
            flow = manager.installed,
            flow2 = manager.untrusted,
            flow3 = manager.available,
            flow4 = manager.statuses,
            flow5 = manager.failed,
        ) { installed, untrusted, available, statuses, failed ->
            ExtensionCatalogMapper.extensions(
                installed = installed,
                untrusted = untrusted,
                available = available,
                statuses = statuses,
                times = ::packageTimes,
                failed = failed,
            )
        }.combine(combine(plugins.installed, reader.pluginIndex, ExtensionCatalogMapper::plugins)) { apks, novels ->
            apks + novels
        }.flowOn(ioDispatcher)

    override fun install(id: String): Flow<InstallStep> = running.follow(id) { start(id) }

    override fun runningInstalls(): Set<String> = running.ids

    override fun cancelInstall(id: String) {
        running.cancel(id)
    }

    private fun start(id: String): Flow<InstallStep> {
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

    override suspend fun refresh(): Int = reader.read()

    override suspend fun uninstall(id: String) {
        val pluginId = id.removePrefix(PLUGIN_PREFIX)
        val loaded = manager.installed.value.firstOrNull { extension -> extension.pkgName == id }
        val isShared = loaded?.isShared ?: isSharedPackage(id)

        when {
            pluginId != id -> check(plugins.uninstall(pluginId)) { "The plugin $pluginId was not removed" }
            isShared -> startActivity(Intent(Intent.ACTION_DELETE, packageUri(id)))
            else -> check(manager.uninstallPrivate(id)) { "No private copy of $id was removed" }
        }
    }

    private fun installPlugin(pluginId: String): Flow<InstallStep> =
        flow {
            val entry = reader.pluginIndex.value.firstOrNull { entry -> entry.id == pluginId }

            if (entry != null) {
                emit(InstallStep.DOWNLOADING)
                emit(if (plugins.install(entry).isSuccess) InstallStep.INSTALLED else InstallStep.ERROR)
            } else {
                emit(InstallStep.ERROR)
            }
        }

    private fun isSharedPackage(pkgName: String): Boolean =
        try {
            application.packageManager.getPackageInfo(pkgName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }

    // The application context has no task of its own, so the system screen starts one.
    private fun startActivity(intent: Intent) {
        application.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun packageUri(pkgName: String): Uri = Uri.fromParts("package", pkgName, null)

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
