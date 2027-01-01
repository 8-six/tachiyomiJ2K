package eu.kanade.tachiyomi.data.browse

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import eu.kanade.tachiyomi.extension.novel.NovelPluginSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject

/** The `pluginSettings` of an installed LNReader plugin, read and stored in the plugin's own storage. */
@Inject
class PluginSourceSettings(
    private val plugins: NovelPluginManager,
    private val settings: NovelPluginSettings,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    /** Null when no installed plugin serves [sourceId] or it declares no settings. */
    suspend fun load(sourceId: Long): List<SourceSettingItem>? {
        val (pluginId, declared) = declared(sourceId) ?: return null

        return withContext(ioDispatcher) { settings.items(pluginId = pluginId, settings = declared) }
    }

    suspend fun apply(
        sourceId: Long,
        change: SourceSettingChange,
    ): List<SourceSettingItem>? {
        val (pluginId, declared) = declared(sourceId) ?: return null

        return withContext(ioDispatcher) {
            settings.store(pluginId = pluginId, settings = declared, change = change)
            settings.items(pluginId = pluginId, settings = declared)
        }
    }

    /** The site of the plugin that serves [sourceId]. */
    fun site(sourceId: Long): String? =
        plugins.installed.value
            .firstOrNull { installed -> installed.entry.sourceId == sourceId }
            ?.run { meta.site }

    // The plugin's id and the settings it declares.
    private fun declared(sourceId: Long): Pair<String, JsonObject>? {
        val plugin =
            plugins.installed.value.firstOrNull { installed -> installed.entry.sourceId == sourceId } ?: return null

        return plugin.meta.pluginSettings?.let { declared -> plugin.id to declared }
    }
}
