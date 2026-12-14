package eu.kanade.tachiyomi.novel.plugins

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** What the app reads from a loaded LNReader plugin (`exports.default`). */
@Serializable
data class NovelPluginMeta(
    val id: String,
    val name: String = "",
    val site: String = "",
    val version: String = "",
    val icon: String? = null,
    /** The plugin's filter definitions: `{key: {label, type, value, options?}}`. */
    val filters: JsonObject? = null,
    /** The plugin's settings: `{key: {label, value, type?, options?}}`. */
    val pluginSettings: JsonObject? = null,
    val imageRequestInit: JsonObject? = null,
    // Serialized field name is fixed by the plugin metadata JSON.
    @Suppress("BooleanPropertyNaming")
    val webStorageUtilized: Boolean = false,
    /** The optional methods the plugin has, among popularNovels, parsePage, resolveUrl... */
    val methods: List<String> = emptyList(),
) {
    @Suppress("DataClassContainsFunctions") // Ported J2K model API: callers use meta.has(method).
    fun has(method: String): Boolean = method in methods
}
