package eu.kanade.tachiyomi.novel.plugin

import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

// 8SIX -->

/**
 * Maps LNReader plugin filters (`{key: {label, type, value, options}}`) to the app's [Filter]s and back to the
 * `{key: {type, value}}` object plugins read in `popularNovels(page, {filters})`.
 */
object NovelPluginFilters {
    interface Keyed {
        val key: String
        val type: String
    }

    class Text(
        override val key: String,
        override val type: String,
        label: String,
        value: String,
    ) : Filter.Text(label, value),
        Keyed

    class Select(
        override val key: String,
        override val type: String,
        label: String,
        val options: List<Pair<String, String>>,
        index: Int,
    ) : Filter.Select<String>(label, options.map { it.first }.toTypedArray(), index),
        Keyed

    class Switch(
        override val key: String,
        override val type: String,
        label: String,
        value: Boolean,
    ) : Filter.CheckBox(label, value),
        Keyed

    class Option(
        val value: String,
        label: String,
        checked: Boolean,
    ) : Filter.CheckBox(label, checked)

    class CheckboxGroup(
        override val key: String,
        override val type: String,
        label: String,
        options: List<Option>,
    ) : Filter.Group<Option>(label, options),
        Keyed

    class TriOption(
        val value: String,
        label: String,
        state: Int,
    ) : Filter.TriState(label, state)

    class ExcludableGroup(
        override val key: String,
        override val type: String,
        label: String,
        options: List<TriOption>,
    ) : Filter.Group<TriOption>(label, options),
        Keyed

    const val TEXT = "Text"
    const val PICKER = "Picker"
    const val CHECKBOX = "Checkbox"
    const val SWITCH = "Switch"
    const val XCHECKBOX = "XCheckbox"
    const val MULTI_TEXT = "MultiText"

    fun toFilterList(definitions: JsonObject?): FilterList {
        if (definitions == null) return FilterList()
        return FilterList(
            definitions.mapNotNull { (key, element) ->
                val def = element as? JsonObject ?: return@mapNotNull null
                val type = def.string("type") ?: return@mapNotNull null
                val label = def.string("label") ?: key
                val value = def["value"]
                val options =
                    (def["options"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }.map {
                        (it.string("label") ?: "") to
                            (it.string("value") ?: "")
                    }
                when (type) {
                    TEXT -> Text(key, type, label, (value as? JsonPrimitive)?.contentOrNull.orEmpty())
                    MULTI_TEXT -> Text(key, type, label, strings(value).joinToString(", "))
                    PICKER -> {
                        val selected = (value as? JsonPrimitive)?.contentOrNull
                        Select(key, type, label, options, options.indexOfFirst { it.second == selected }.coerceAtLeast(0))
                    }
                    SWITCH -> Switch(key, type, label, (value as? JsonPrimitive)?.booleanOrNull ?: false)
                    CHECKBOX -> {
                        val checked = strings(value).toSet()
                        CheckboxGroup(key, type, label, options.map { Option(it.second, it.first, it.second in checked) })
                    }
                    XCHECKBOX -> {
                        val obj = value as? JsonObject
                        val include = strings(obj?.get("include")).toSet()
                        val exclude = strings(obj?.get("exclude")).toSet()
                        ExcludableGroup(
                            key,
                            type,
                            label,
                            options.map {
                                val state =
                                    when (it.second) {
                                        in include -> Filter.TriState.STATE_INCLUDE
                                        in exclude -> Filter.TriState.STATE_EXCLUDE
                                        else -> Filter.TriState.STATE_IGNORE
                                    }
                                TriOption(it.second, it.first, state)
                            },
                        )
                    }
                    else -> null
                }
            },
        )
    }

    /** The values plugins read: `{key: {type, value}}`. */
    fun toValues(filters: FilterList): JsonObject =
        buildJsonObject {
            filters.forEach { filter ->
                val keyed = filter as? Keyed ?: return@forEach
                put(
                    keyed.key,
                    buildJsonObject {
                        put("type", keyed.type)
                        put("value", valueOf(filter))
                    },
                )
            }
        }

    private fun valueOf(filter: Filter<*>): JsonElement =
        when (filter) {
            is Text ->
                if (filter.type == MULTI_TEXT) {
                    buildJsonArray {
                        filter.state
                            .split(
                                ',',
                            ).map(String::trim)
                            .filter(String::isNotEmpty)
                            .forEach { add(JsonPrimitive(it)) }
                    }
                } else {
                    JsonPrimitive(filter.state)
                }
            is Select ->
                JsonPrimitive(
                    filter.options
                        .getOrNull(filter.state)
                        ?.second
                        .orEmpty(),
                )
            is Switch -> JsonPrimitive(filter.state)
            is CheckboxGroup -> buildJsonArray { filter.state.filter { it.state }.forEach { add(JsonPrimitive(it.value)) } }
            is ExcludableGroup ->
                buildJsonObject {
                    put("include", buildJsonArray { filter.state.filter { it.isIncluded() }.forEach { add(JsonPrimitive(it.value)) } })
                    put("exclude", buildJsonArray { filter.state.filter { it.isExcluded() }.forEach { add(JsonPrimitive(it.value)) } })
                }
            else -> JsonPrimitive(null as String?)
        }

    /** True when the user changed a filter from the plugin's default. */
    fun differsFromDefaults(
        filters: FilterList,
        definitions: JsonObject?,
    ): Boolean = toValues(filters) != toValues(toFilterList(definitions))

    private fun JsonObject.string(name: String) = (this[name] as? JsonPrimitive)?.contentOrNull

    private fun strings(element: JsonElement?): List<String> =
        (element as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            ?: (element as? JsonPrimitive)?.contentOrNull?.let(::listOf)
            ?: emptyList()
}
// 8SIX <--
