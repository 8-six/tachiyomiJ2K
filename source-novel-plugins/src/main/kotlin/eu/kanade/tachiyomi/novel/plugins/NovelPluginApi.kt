package eu.kanade.tachiyomi.novel.plugins

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

/** The LNReader plugin API with Kotlin types. [call] runs a plugin method (see [NovelJsContext.call]). */
class NovelPluginApi(
    private val call: suspend (method: String, args: JsonArray) -> JsonElement,
) {
    /** `popularNovels(page, {showLatestNovels, filters})`. Null [filters] uses the plugin's defaults. */
    suspend fun popularNovels(
        page: Int,
        showLatestNovels: Boolean = false,
        filters: JsonObject? = null,
    ): List<NovelItem> =
        decodeList(
            call(
                "popularNovels",
                buildJsonArray {
                    add(JsonPrimitive(page))
                    add(
                        buildJsonObject {
                            put(key = "showLatestNovels", value = showLatestNovels)
                            filters?.let { put(key = "filters", element = it) }
                        },
                    )
                },
            ),
        )

    suspend fun searchNovels(
        term: String,
        page: Int,
    ): List<NovelItem> = decodeList(call("searchNovels", args(JsonPrimitive(term), JsonPrimitive(page))))

    suspend fun parseNovel(path: String): SourceNovel =
        novelJson.decodeFromJsonElement(SourceNovel.serializer(), call("parseNovel", args(JsonPrimitive(path))))

    suspend fun parsePage(
        path: String,
        page: String,
    ): SourcePage =
        novelJson
            .decodeFromJsonElement(
                SourcePage.serializer(),
                call("parsePage", args(JsonPrimitive(path), JsonPrimitive(page))),
            )

    /** The chapter's HTML. */
    suspend fun parseChapter(path: String): String {
        val html = call("parseChapter", args(JsonPrimitive(path))) as? JsonPrimitive

        if (html == null || !html.isString) throw InvalidChapterResponse()
        return html.content
    }

    suspend fun resolveUrl(
        path: String,
        isNovel: Boolean,
    ): String? =
        (call("resolveUrl", args(JsonPrimitive(path), JsonPrimitive(isNovel))) as? JsonPrimitive)?.contentOrNull

    private fun args(vararg values: JsonElement): JsonArray = JsonArray(values.toList())

    private fun decodeList(value: JsonElement): List<NovelItem> {
        val array = value as? JsonArray ?: return emptyList()

        return array.mapNotNull { item ->
            try {
                novelJson.decodeFromJsonElement(NovelItem.serializer(), item)
            } catch (_: SerializationException) {
                // A broken entry must not drop the valid entries next to it.
                null
            }
        }
    }
}
