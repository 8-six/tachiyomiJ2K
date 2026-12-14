package eu.kanade.tachiyomi.novel.plugins

import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.concurrent.ConcurrentHashMap

internal class NovelJsHostStorage(
    private val pluginId: String,
    private val storage: NovelPluginStorage,
    private val site: () -> String,
) {
    fun get(args: Array<Any?>): String? {
        val key = stringArg(args, 0, "key")

        if (NovelPluginStorage.isReserved(key)) return null
        requireStorageKey(key)

        return storage.get(pluginId = pluginId, key = key)?.takeIf { it.length <= NovelPluginStorage.MAX_VALUE_CHARS }
    }

    fun set(args: Array<Any?>) {
        val key = stringArg(args, 0, "key")

        if (NovelPluginStorage.isReserved(key)) return
        requireStorageKey(key)
        val value = stringArg(args, 1, "value")

        require(value.length <= NovelPluginStorage.MAX_VALUE_CHARS) {
            "Storage value too large: ${value.length} chars"
        }

        val expires = (args.getOrNull(2) as? Number)?.toLong() ?: 0L

        storage.set(pluginId = pluginId, key = key, value = value, expires = expires)
    }

    fun delete(args: Array<Any?>) {
        val key = stringArg(args, 0, "key")

        if (NovelPluginStorage.isReserved(key)) return
        requireStorageKey(key)
        storage.delete(pluginId = pluginId, key = key)
    }

    fun keys(): String =
        buildJsonArray {
            storage
                .keys(pluginId)
                .asSequence()
                .filterNot(NovelPluginStorage::isReserved)
                .filter { it.length <= NovelPluginStorage.MAX_KEY_CHARS }
                .take(NovelPluginStorage.MAX_KEYS)
                .forEach { add(it) }
        }.toString()

    fun web(args: Array<Any?>): String? {
        val kind = stringArg(args, 0, "kind")
        val origin = site().toHttpUrlOrNull()?.webOrigin() ?: return null
        val stored =
            when (kind) {
                "local" -> {
                    storage.get(
                        pluginId = pluginId,
                        key = NovelPluginStorage.webStorageKey(kind = kind, origin = origin),
                    )
                }

                "session" -> {
                    sessionStorage[pluginId to origin]
                }

                else -> {
                    null
                }
            }

        return stored?.takeIf { it.length <= NovelPluginStorage.MAX_VALUE_CHARS }
    }

    private fun requireStorageKey(key: String) {
        require(key.length <= NovelPluginStorage.MAX_KEY_CHARS) {
            "Storage key too long: ${key.length} chars"
        }
    }

    private fun stringArg(
        args: Array<Any?>,
        index: Int,
        name: String,
    ): String = args.getOrNull(index) as? String ?: throw IllegalArgumentException("$name must be a string")

    companion object {
        private val sessionStorage = ConcurrentHashMap<Pair<String, String>, String>()

        /** Saves the sessionStorage snapshot captured from the plugin's site WebView. */
        fun saveSessionStorage(
            pluginId: String,
            origin: String,
            value: String,
        ) {
            if (value.length <= NovelPluginStorage.MAX_VALUE_CHARS) {
                sessionStorage[pluginId to origin] = value
            }
        }

        /** Drops the sessionStorage of an uninstalled plugin. */
        fun clearSessionStorage(pluginId: String) {
            for (key in sessionStorage.keys.toList()) {
                if (key.first == pluginId) sessionStorage.remove(key)
            }
        }
    }
}
