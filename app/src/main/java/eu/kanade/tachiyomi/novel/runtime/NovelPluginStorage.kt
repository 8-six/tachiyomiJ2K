package eu.kanade.tachiyomi.novel.runtime

import java.util.concurrent.ConcurrentHashMap

// 8SIX -->

/**
 * The persistent `@libs/storage` of LNReader plugins, one namespace per plugin id. Values are the JSON items the
 * runtime writes; [expires] (epoch millis, 0 for never) lets the app drop stale entries without parsing them.
 */
interface NovelPluginStorage {
    fun get(
        pluginId: String,
        key: String,
    ): String?

    fun set(
        pluginId: String,
        key: String,
        value: String,
        expires: Long,
    )

    fun delete(
        pluginId: String,
        key: String,
    )

    /** The plugin's own keys. Keys the app reserves (see [webStorageKey]) are left out. */
    fun keys(pluginId: String): List<String>

    fun clear(pluginId: String)

    companion object {
        /** Where the `localStorage`/`sessionStorage` captured from the site's WebView is kept for a plugin. */
        fun webStorageKey(
            kind: String,
            origin: String,
        ) = "\u0000$kind:$origin"

        fun isReserved(key: String) = key.startsWith('\u0000')
    }
}

internal fun okhttp3.HttpUrl.webOrigin(): String =
    newBuilder()
        .encodedPath("/")
        .query(null)
        .fragment(null)
        .username("")
        .password("")
        .build()
        .toString()

/** Storage kept in memory: unit tests, and plugins run without the app's database. */
class InMemoryNovelPluginStorage : NovelPluginStorage {
    private val values = ConcurrentHashMap<String, ConcurrentHashMap<String, String>>()

    private fun of(pluginId: String) = values.getOrPut(pluginId) { ConcurrentHashMap() }

    override fun get(
        pluginId: String,
        key: String,
    ): String? = of(pluginId)[key]

    override fun set(
        pluginId: String,
        key: String,
        value: String,
        expires: Long,
    ) {
        of(pluginId)[key] = value
    }

    override fun delete(
        pluginId: String,
        key: String,
    ) {
        of(pluginId).remove(key)
    }

    override fun keys(pluginId: String): List<String> = of(pluginId).keys.filterNot(NovelPluginStorage::isReserved).sorted()

    override fun clear(pluginId: String) {
        values.remove(pluginId)
    }
}
// 8SIX <--
