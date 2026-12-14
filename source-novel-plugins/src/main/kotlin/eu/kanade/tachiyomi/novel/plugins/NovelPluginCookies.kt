package eu.kanade.tachiyomi.novel.plugins

import okhttp3.Cookie
import okhttp3.HttpUrl

/**
 * Cookie storage of plugin requests. Every call carries the plugin id so implementations keep each plugin's cookies
 * isolated from the others and from the app's own cookie store.
 */
interface NovelPluginCookies {
    fun load(
        pluginId: String,
        url: HttpUrl,
    ): List<Cookie>

    fun save(
        pluginId: String,
        url: HttpUrl,
        cookies: List<Cookie>,
    )

    companion object {
        val None: NovelPluginCookies =
            object : NovelPluginCookies {
                override fun load(
                    pluginId: String,
                    url: HttpUrl,
                ): List<Cookie> = emptyList()

                override fun save(
                    pluginId: String,
                    url: HttpUrl,
                    cookies: List<Cookie>,
                ) = Unit
            }
    }
}
