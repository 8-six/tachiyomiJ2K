package eu.kanade.tachiyomi.data.extension

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.net.toUri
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
import eu.kanade.tachiyomi.network.AndroidCookieJar
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * One installed extension or plugin over the list's catalog, the loaded sources and the hidden sources. A shared
 * package goes through Android's uninstall dialog, which sends the removal back through the package receiver; a
 * private copy and a plugin go at once.
 */
@Suppress("LongParameterList") // The manager, preferences and network it binds into one details operation.
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AppExtensionDetailsCatalog(
    private val application: Application,
    private val catalog: AppExtensionsCatalog,
    private val manager: ExtensionManager,
    private val plugins: NovelPluginManager,
    private val preferences: Preferences,
    private val network: NetworkHelper,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ExtensionDetailsCatalog {
    override fun details(id: String): Flow<ExtensionDetails?> =
        combine(
            flow = catalog.extensions,
            flow2 = manager.installed,
            flow3 = plugins.installed,
            flow4 = preferences.hiddenSources().changes(),
            flow5 = manager.statuses,
        ) { extensions, installed, novels, hidden, statuses ->
            ExtensionDetailsMapper.details(
                info = extensions.firstOrNull { extension -> extension.id == id },
                installed = installed,
                plugins = novels,
                hiddenSources = hidden,
                isSharedPackage = ::isSharedPackage,
                repoUrls =
                    buildMap {
                        statuses.forEach { (pkgName, status) ->
                            status.repoUrl?.let { repoUrl -> put(key = pkgName, value = repoUrl) }
                        }
                    },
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
        setSourcesEnabled(sourceIds = listOf(sourceId), isEnabled = isEnabled)
    }

    override suspend fun setSourcesEnabled(
        sourceIds: Collection<Long>,
        isEnabled: Boolean,
    ) {
        val hidden = preferences.hiddenSources()
        val keys = sourceIds.mapTo(mutableSetOf()) { sourceId -> sourceId.toString() }

        hidden.set(if (isEnabled) hidden.get() - keys else hidden.get() + keys)
    }

    override suspend fun clearCookies(urls: List<String>): Int =
        withContext(ioDispatcher) {
            val jar = network.cookieJar as? AndroidCookieJar

            if (jar == null) {
                0
            } else {
                urls.distinct().sumOf { url -> url.toHttpUrlOrNull()?.let(jar::remove) ?: 0 }
            }
        }

    override fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: ActivityNotFoundException) {
            // No browser can take the link; nothing else to offer.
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
}
