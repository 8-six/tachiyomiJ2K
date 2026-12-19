package eu.kanade.tachiyomi.data.browse

import android.util.Log
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.reader.callSource
import eu.kanade.tachiyomi.di.MainDispatcher
import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.settings.ExtensionSourceSettings
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsRepository
import eu.kanade.tachiyomi.source.ConfigurableSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Extension sources through their own preference screen, LNReader plugins through their `pluginSettings`. */
@Inject
@ContributesBinding(AppScope::class)
class AppSourceSettingsRepository(
    private val registry: SourceRegistry,
    private val extensions: ExtensionSourceSettings,
    private val plugins: PluginSourceSettings,
    @param:MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : SourceSettingsRepository {
    override suspend fun load(sourceId: Long): List<SourceSettingItem>? =
        settled(sourceId) {
            val source = registry.get(sourceId) as? ConfigurableSource

            if (source != null) withContext(mainDispatcher) { extensions.items(source) } else plugins.load(sourceId)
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
