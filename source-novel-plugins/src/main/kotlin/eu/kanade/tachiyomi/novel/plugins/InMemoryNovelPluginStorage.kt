package eu.kanade.tachiyomi.novel.plugins

import java.util.concurrent.ConcurrentHashMap

/** Storage kept in memory: unit tests, and plugins run without the app's database. */
class InMemoryNovelPluginStorage : NovelPluginStorage {
    private val values = ConcurrentHashMap<String, ConcurrentHashMap<String, String>>()

    override fun get(
        pluginId: String,
        key: String,
    ): String? = values[pluginId]?.get(key)

    override fun set(
        pluginId: String,
        key: String,
        value: String,
        expires: Long,
    ) {
        values.computeIfAbsent(pluginId) { ConcurrentHashMap() }[key] = value
    }

    override fun delete(
        pluginId: String,
        key: String,
    ) {
        values[pluginId]?.remove(key)
    }

    override fun keys(pluginId: String): List<String> =
        values[pluginId]
            .orEmpty()
            .keys
            .asSequence()
            .filterNot(NovelPluginStorage::isReserved)
            .sorted()
            .toList()

    override fun clear(pluginId: String) {
        values.remove(pluginId)
    }
}
