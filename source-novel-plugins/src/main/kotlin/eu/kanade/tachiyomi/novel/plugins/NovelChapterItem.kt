package eu.kanade.tachiyomi.novel.plugins

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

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
    @Suppress("DataClassContainsFunctions") // Ported J2K model API: callers use chapter.scanlatorText().
    fun scanlatorText(): String? =
        when (scanlator) {
            is JsonArray -> scanlator.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.joinToString(", ")
            is JsonPrimitive -> scanlator.contentOrNull
            is JsonObject, null -> null
        }?.takeIf(String::isNotBlank)
}
