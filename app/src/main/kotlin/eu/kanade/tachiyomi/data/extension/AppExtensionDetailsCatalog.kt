package eu.kanade.tachiyomi.data.extension

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionDetails
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionDetailsCatalog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

/**
 * One installed extension or plugin over the list's catalog, the loaded sources and the hidden sources. A shared
 * package goes through Android's uninstall dialog, which sends the removal back through the package receiver; a
 * private copy and a plugin go at once.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AppExtensionDetailsCatalog(
    private val application: Application,
    private val catalog: AppExtensionsCatalog,
    private val manager: ExtensionManager,
    private val plugins: NovelPluginManager,
    private val preferences: Preferences,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ExtensionDetailsCatalog {
    override fun details(id: String): Flow<ExtensionDetails?> =
        combine(
            flow = catalog.extensions,
            flow2 = manager.installed,
            flow3 = plugins.installed,
            flow4 = preferences.hiddenSources().changes(),
        ) { extensions, installed, novels, hidden ->
            ExtensionDetailsMapper.details(
                info = extensions.firstOrNull { extension -> extension.id == id },
                installed = installed,
                plugins = novels,
                hiddenSources = hidden,
                isSharedPackage = ::isSharedPackage,
            )
        }.distinctUntilChanged()
            .flowOn(ioDispatcher)

    override suspend fun uninstall(id: String) {
        val pluginId = id.removePrefix(AppExtensionsCatalog.PLUGIN_PREFIX)
        val loaded = manager.installed.value.firstOrNull { extension -> extension.pkgName == id }
        val isShared = loaded?.isShared ?: isSharedPackage(id)

        when {
            pluginId != id -> check(plugins.uninstall(pluginId)) { "The plugin $pluginId was not removed" }
            isShared -> startActivity(Intent(Intent.ACTION_DELETE, packageUri(id)))
            else -> check(manager.uninstallPrivate(id)) { "No private copy of $id was removed" }
        }
    }

    override fun openAppInfo(id: String) {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri(id)))
    }

    override suspend fun setSourceEnabled(
        sourceId: Long,
        isEnabled: Boolean,
    ) {
        val hidden = preferences.hiddenSources()
        val key = sourceId.toString()

        hidden.set(if (isEnabled) hidden.get() - key else hidden.get() + key)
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
}
