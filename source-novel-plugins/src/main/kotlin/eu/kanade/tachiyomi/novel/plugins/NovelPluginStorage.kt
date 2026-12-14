package eu.kanade.tachiyomi.novel.plugins

/**
 * Persistent storage of LNReader plugins (`@libs/storage` and `localStorage`), one namespace per plugin id.
 * Values are strings written by the runtime; [expires] is epoch milliseconds, 0 for never.
 * Implementations must keep plugins isolated: every operation is scoped to [pluginId].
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
        const val MAX_KEY_CHARS = 1024
        const val MAX_VALUE_CHARS = 1 shl 20
        const val MAX_KEYS = 4096

        /** Where the `localStorage`/`sessionStorage` captured from the site's WebView is kept for a plugin. */
        fun webStorageKey(
            kind: String,
            origin: String,
        ): String = "\u0000$kind:$origin"

        fun isReserved(key: String): Boolean = key.startsWith('\u0000')
    }
}
