package eu.kanade.tachiyomi.data.browse

import android.util.Log
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.reader.callSource
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.di.MainDispatcher
import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.settings.ExtensionSourceSettings
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsRepository
import eu.kanade.tachiyomi.network.AndroidCookieJar
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Extension sources through their own preference screen, LNReader plugins through their `pluginSettings`. */
@Inject
@ContributesBinding(AppScope::class)
class AppSourceSettingsRepository(
    private val registry: SourceRegistry,
    private val extensions: ExtensionSourceSettings,
    private val plugins: PluginSourceSettings,
    private val network: NetworkHelper,
    @param:MainDispatcher private val mainDispatcher: CoroutineDispatcher,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SourceSettingsRepository {
    override suspend fun load(sourceId: Long): List<SourceSettingItem>? =
        settled(sourceId) {
            val source = registry.get(sourceId)

            if (source is ConfigurableSource) {
                withContext(mainDispatcher) { extensions.items(source) }
            } else {
                // One that is installed and declares none has none; one that is gone could not be read.
                plugins.load(sourceId) ?: source?.let { emptyList() }
            }
        }

    override suspend fun apply(
        sourceId: Long,
        change: SourceSettingChange,
    ): List<SourceSettingItem>? =
        settled(sourceId) {
            val source = registry.get(sourceId) as? ConfigurableSource

            if (source != null) {
                withContext(mainDispatcher) { extensions.apply(source = source, change = change) }
            } else {
                plugins.apply(sourceId = sourceId, change = change)
            }
        }

    override suspend fun clearCookies(sourceId: Long): Int =
        withContext(ioDispatcher) {
            val jar = network.cookieJar as? AndroidCookieJar
            val url =
                callSource { (registry.get(sourceId) as? HttpSource)?.baseUrl }.getOrNull() ?: plugins.site(sourceId)

            url?.toHttpUrlOrNull()?.let { site -> jar?.remove(site) } ?: 0
        }

    // Extension and plugin code may throw anything; the screen shows a failure instead of crashing.
    private suspend fun settled(
        sourceId: Long,
        block: suspend () -> List<SourceSettingItem>?,
    ): List<SourceSettingItem>? =
        callSource(block).getOrElse { error ->
            Log.w(TAG, "Settings of source $sourceId failed", error)
            null
        }

    private companion object {
        const val TAG = "SourceSettings"
    }
}
