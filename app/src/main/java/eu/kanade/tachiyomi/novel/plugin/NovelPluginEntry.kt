package eu.kanade.tachiyomi.novel.plugin

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import java.security.MessageDigest
import java.util.Locale

// 8SIX -->

/** An entry of an LNReader plugin repository index (`plugins.min.json`). */
@Serializable
data class NovelPluginEntry(
    val id: String,
    val name: String,
    val site: String = "",
    /** The language's native name ("Português", "日本語"), as LNReader writes it. See [NovelPluginLanguages]. */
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

    /** The source id: like extension sources, the first 8 bytes of an MD5, sign bit cleared. */
    val sourceId: Long get() = sourceIdOf(id)

    companion object {
        fun sourceIdOf(pluginId: String): Long {
            val bytes = MessageDigest.getInstance("MD5").digest("lnreader/$pluginId".toByteArray())
            return (0..7).map { bytes[it].toLong() and 0xff shl 8 * (7 - it) }.reduce(Long::or) and Long.MAX_VALUE
        }

        private val json = Json { ignoreUnknownKeys = true }

        /**
         * Reads an LNReader index: a JSON array of plugins with `id`, `site` and `url`. Returns null for anything
         * else (an extension repository, a page), so callers can tell the two repository kinds apart.
         */
        fun parseIndex(
            text: String,
            repoUrl: String,
        ): List<NovelPluginEntry>? {
            val array = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonArray ?: return null
            val first = array.firstOrNull() as? JsonObject ?: return null
            if ("id" !in first || "url" !in first || "site" !in first || "pkg" in first) return null
            return array.mapNotNull { element ->
                runCatching { json.decodeFromJsonElement<NovelPluginEntry>(element).copy(repoUrl = repoUrl) }.getOrNull()
            }
        }

        /** Compares dotted versions numerically: "2.10.0" is newer than "2.9.1". */
        fun compareVersions(
            a: String,
            b: String,
        ): Int {
            val x = a.split('.', '-').map { it.toIntOrNull() ?: 0 }
            val y = b.split('.', '-').map { it.toIntOrNull() ?: 0 }
            for (i in 0 until maxOf(x.size, y.size)) {
                val c = x.getOrElse(i) { 0 }.compareTo(y.getOrElse(i) { 0 })
                if (c != 0) return c
            }
            return 0
        }
    }
}

/** LNReader names languages natively; the app uses ISO 639-1 codes like the extensions. */
object NovelPluginLanguages {
    private val codes =
        mapOf(
            "العربية" to "ar",
            "বাংলা" to "bn",
            "中文" to "zh",
            "汉语" to "zh",
            "漢語" to "zh",
            "english" to "en",
            "français" to "fr",
            "bahasa indonesia" to "id",
            "日本語" to "ja",
            "한국어" to "ko",
            "조선말" to "ko",
            "polski" to "pl",
            "português" to "pt-BR",
            "русский" to "ru",
            "español" to "es",
            "ไทย" to "th",
            "türkçe" to "tr",
            "українська" to "uk",
            "tiếng việt" to "vi",
            "deutsch" to "de",
            "italiano" to "it",
            "filipino" to "fil",
            "multi" to "all",
        )

    fun isoCode(nativeName: String): String {
        // Names may carry bidi marks ("‎العربية") or list variants ("中文, 汉语, 漢語")
        val clean = nativeName.replace(Regex("[\\u200E\\u200F\\u202A-\\u202E]"), "").trim().lowercase(Locale.ROOT)
        codes[clean]?.let { return it }
        clean
            .split(',')
            .map(String::trim)
            .firstNotNullOfOrNull(codes::get)
            ?.let { return it }
        return Locale.getAvailableLocales().firstOrNull { it.getDisplayLanguage(it).equals(clean, ignoreCase = true) }?.language ?: "other"
    }
}
// 8SIX <--
