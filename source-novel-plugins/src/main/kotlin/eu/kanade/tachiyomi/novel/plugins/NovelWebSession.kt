package eu.kanade.tachiyomi.novel.plugins

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * The log-in a plugin's site keeps in web storage, captured from the WebView when the user closes it. Only a page of
 * the plugin's own origin is read; localStorage goes to the plugin's storage, sessionStorage stays in memory. Cookies
 * are not captured here: they stay in the shared WebView store that OkHttp reads, and backups never include them.
 * Nothing here logs a value.
 */
class NovelWebSession(
    private val pluginId: String,
    private val site: String,
    private val storage: NovelPluginStorage,
) {
    /** Saves the `{"local": {...}, "session": {...}}` [snapshot] of [pageUrl]. False when nothing was saved. */
    fun save(
        pageUrl: String,
        snapshot: String,
    ): Boolean {
        val origin = site.toHttpUrlOrNull()?.webOrigin()
        val isOwnPage = origin != null && NovelJsHost.isSameOrigin(url = pageUrl, site = site)
        val parsed = parse(snapshot).takeIf { isOwnPage }

        if (parsed == null || origin == null) return false

        val local = limited(parsed["local"])
        val session = limited(parsed["session"])

        storage.set(
            pluginId = pluginId,
            key = NovelPluginStorage.webStorageKey(kind = "local", origin = origin),
            value = local.toString(),
            expires = 0L,
        )
        NovelJsHost.saveSessionStorage(pluginId = pluginId, origin = origin, value = session.toString())

        return true
    }

    private fun parse(snapshot: String): JsonObject? =
        try {
            snapshot.takeIf { it.length <= MAX_SNAPSHOT_CHARS }?.let { text ->
                Json.parseToJsonElement(text).jsonObject
            }
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

    // String values only, up to the key count and value size LNReader's session capture allows.
    private fun limited(element: JsonElement?): JsonObject =
        buildJsonObject {
            val entries = (element as? JsonObject)?.entries.orEmpty()

            entries
                .asSequence()
                .filter { (key, value) -> value is JsonPrimitive && value.isString && key.length <= MAX_KEY_CHARS }
                .filter { (_, value) -> (value as JsonPrimitive).content.length <= MAX_VALUE_CHARS }
                .take(MAX_KEYS)
                .forEach { (key, value) -> put(key, value) }
        }

    companion object {
        const val MAX_SNAPSHOT_CHARS = 200_000
        const val MAX_KEYS = 256
        const val MAX_VALUE_CHARS = 16 shl 10
        private const val MAX_KEY_CHARS = NovelPluginStorage.MAX_KEY_CHARS
    }
}
