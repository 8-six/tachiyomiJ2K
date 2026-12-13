package eu.kanade.tachiyomi.novel.runtime

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

// 8SIX -->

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
    val webStorageUtilized: Boolean = false,
    /** The optional methods the plugin has, among popularNovels, parsePage, resolveUrl... */
    val methods: List<String> = emptyList(),
) {
    fun has(method: String) = method in methods
}

/** An entry in a list (popular, latest, search). [path] is relative to the plugin's site unless absolute. */
@Serializable
data class NovelItem(
    val name: String = "",
    val path: String = "",
    val cover: String? = null,
)

@Serializable
data class NovelChapterItem(
    val name: String = "",
    val path: String = "",
    val releaseTime: String? = null,
    val chapterNumber: Double? = null,
    /** The page of the chapter list this chapter is on, for plugins that split it (see [SourceNovel.totalPages]). */
    val page: String? = null,
    /** A name or a list of names. */
    val scanlator: JsonElement? = null,
) {
    fun scanlatorText(): String? =
        when (scanlator) {
            is JsonArray -> scanlator.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.joinToString(", ")
            is JsonPrimitive -> scanlator.contentOrNull
            else -> null
        }?.takeIf(String::isNotBlank)
}

@Serializable
data class SourceNovel(
    val name: String = "",
    val path: String = "",
    val cover: String? = null,
    val genres: String? = null,
    val summary: String? = null,
    val author: String? = null,
    val artist: String? = null,
    /** One of LNReader's NovelStatus values: "Ongoing", "Completed", "On Hiatus"... */
    val status: String? = null,
    val rating: Double? = null,
    val chapters: List<NovelChapterItem> = emptyList(),
    /** Set when the chapter list has more pages, read with `parsePage(path, page)`. */
    val totalPages: Int? = null,
)

@Serializable
data class SourcePage(
    val chapters: List<NovelChapterItem> = emptyList(),
)

/** A plugin call failed: [code] is the plugin's PluginError value (Cloudflare, NotFound...) when it gave one. */
class NovelPluginException(
    message: String,
    val code: String? = null,
    val status: Int? = null,
    val url: String? = null,
    val jsStack: String? = null,
    cause: Throwable? = null,
) : Exception(message, cause) {
    /** The site asked for a check (Cloudflare, captcha) or a login that only its WebView can pass. */
    val needsWebView: Boolean
        get() = code == CAPTCHA || code == CLOUDFLARE || code == AUTH_REQUIRED

    companion object {
        const val CAPTCHA = "Captcha error, please open in webview"
        const val CLOUDFLARE = "Cloudflare is blocking requests. Try again later."
        const val AUTH_REQUIRED = "Authentication required. Please log in via WebView."
    }
}

/** Plugins return loosely typed JSON (numbers as strings, extra fields): read it leniently. */
internal val novelJson =
    Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }
// 8SIX <--
