package eu.kanade.tachiyomi.extension.novel

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

/** An entry of an LNReader plugin repository index (plugins.min.json). */
@Serializable
data class NovelPluginEntry(
    val id: String,
    val name: String,
    val site: String = "",
    val lang: String = "",
    val version: String = "0.0.0",
    val url: String,
    val iconUrl: String? = null,
    /** Index URL of the repository the entry came from. Not in the index: the app sets it. */
    val repoUrl: String = "",
    val customCSS: String? = null,
    val customJS: String? = null,
) {
    val language: String get() = NovelPluginLanguages.isoCode(lang)

    val sourceId: Long get() = NovelPluginSource.sourceIdOf(id)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /**
         * Reads an LNReader index: a JSON array of plugins with id, site and url. Returns null for anything
         * else (an extension repository, a page), so callers can tell the two repository kinds apart.
         */
        fun parseIndex(
            text: String,
            repoUrl: String,
        ): List<NovelPluginEntry>? {
            val array =
                try {
                    json.parseToJsonElement(text) as? JsonArray
                } catch (_: SerializationException) {
                    null
                }

            if (array == null || !isPluginIndex(array)) return null

            return array.mapNotNull { element -> parseEntry(element = element, repoUrl = repoUrl) }
        }

        /** Compares dotted versions numerically: 2.10.0 is newer than 2.9.1. */
        fun compareVersions(
            a: String,
            b: String,
        ): Int {
            val x = a.split('.', '-').map { part -> part.toIntOrNull() ?: 0 }
            val y = b.split('.', '-').map { part -> part.toIntOrNull() ?: 0 }

            for (i in 0..<maxOf(a = x.size, b = y.size)) {
                val comparison = x.getOrElse(i) { 0 }.compareTo(y.getOrElse(i) { 0 })

                if (comparison != 0) return comparison
            }

            return 0
        }

        private fun parseEntry(
            element: JsonElement,
            repoUrl: String,
        ): NovelPluginEntry? =
            try {
                json
                    .decodeFromJsonElement<NovelPluginEntry>(element)
                    .copy(repoUrl = repoUrl)
                    .takeIf { entry -> entry.id.isNotBlank() && entry.url.isNotBlank() }
            } catch (_: IllegalArgumentException) {
                null
            }

        private fun isPluginIndex(array: JsonArray): Boolean {
            val first = array.firstOrNull() as? JsonObject

            return first != null && isIndexObject(first)
        }

        private fun isIndexObject(first: JsonObject): Boolean {
            if ("pkg" in first) return false

            val hasId = "id" in first
            val hasUrl = "url" in first
            val hasSite = "site" in first

            return hasId && hasUrl && hasSite
        }
    }
}
