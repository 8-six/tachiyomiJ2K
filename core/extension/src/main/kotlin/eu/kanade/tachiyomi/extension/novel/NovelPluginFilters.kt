package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

/**
 * An LNReader plugin's `filters` (`{key: {label, type, value, options?}}`) as extension filters, so the browse screen
 * shows them as it shows any source's, and back as the `{key: {type, value}}` object `popularNovels` reads. Types are
 * LNReader's: Text, Switch, Picker, Checkbox (a group of boxes) and XCheckbox (a group to include or exclude); other
 * types are left out.
 */
object NovelPluginFilters {
    private const val TEXT = "Text"
    private const val SWITCH = "Switch"
    private const val PICKER = "Picker"
    private const val CHECKBOX = "Checkbox"
    private const val EXCLUDABLE = "XCheckbox"
    private const val INCLUDE = "include"
    private const val LABEL = "label"
    private const val VALUE = "value"
    private const val EXCLUDE = "exclude"

    fun filterList(definitions: JsonObject?): FilterList =
        FilterList(
            definitions.orEmpty().mapNotNull { (key, definition) ->
                (definition as? JsonObject)?.let { filter -> filterOf(key = key, definition = filter) }
            },
        )

    /** The values of the plugin's filters in [filters], or null when it holds none, for the plugin's defaults. */
    fun values(filters: FilterList): JsonObject? {
        val values = filters.mapNotNull(::valueOf)

        return if (values.isEmpty()) null else JsonObject(values.toMap())
    }

    private fun filterOf(
        key: String,
        definition: JsonObject,
    ): Filter<*>? {
        val label = definition.string(LABEL) ?: key
        val value = definition[VALUE]
        val options = optionsOf(definition["options"])

        return when (definition.string("type")) {
            TEXT -> {
                Text(key = key, name = label, state = (value as? JsonPrimitive)?.contentOrNull.orEmpty())
            }

            SWITCH -> {
                Switch(key = key, name = label, state = (value as? JsonPrimitive)?.booleanOrNull == true)
            }

            PICKER -> {
                val selected = (value as? JsonPrimitive)?.contentOrNull

                Picker(
                    key = key,
                    name = label,
                    options = options,
                    state = options.indexOfFirst { option -> option.second == selected }.coerceAtLeast(0),
                ).takeIf { options.isNotEmpty() }
            }

            CHECKBOX -> {
                val checked = strings(value)

                CheckboxGroup(
                    key = key,
                    name = label,
                    state =
                        options.map { (name, option) ->
                            Option(name = name, value = option, isChecked = option in checked)
                        },
                )
            }

            EXCLUDABLE -> {
                val included = strings((value as? JsonObject)?.get(INCLUDE))
                val excluded = strings((value as? JsonObject)?.get(EXCLUDE))

                ExcludableGroup(
                    key = key,
                    name = label,
                    state =
                        options.map { (name, option) ->
                            ExcludableOption(name = name, value = option, state = stateOf(option, included, excluded))
                        },
                )
            }

            else -> {
                null
            }
        }
    }

    private fun valueOf(filter: Filter<*>): Pair<String, JsonElement>? =
        when (filter) {
            is Text -> filter.key to entry(TEXT, JsonPrimitive(filter.state))

            is Switch -> filter.key to entry(SWITCH, JsonPrimitive(filter.state))

            is Picker -> filter.key to entry(PICKER, JsonPrimitive(filter.optionValues.getOrElse(filter.state) { "" }))

            is CheckboxGroup -> filter.key to entry(CHECKBOX, JsonArray(filter.checkedValues().map(::JsonPrimitive)))

            is ExcludableGroup -> filter.key to entry(EXCLUDABLE, filter.json())

            is Filter.Header, is Filter.Separator, is Filter.Select<*>, is Filter.Text, is Filter.CheckBox,
            is Filter.TriState, is Filter.Group<*>, is Filter.Sort,
            -> null
        }

    private fun entry(
        type: String,
        value: JsonElement,
    ): JsonObject =
        buildJsonObject {
            put(key = "type", value = type)
            put(key = VALUE, element = value)
        }

    private fun stateOf(
        value: String,
        included: Set<String>,
        excluded: Set<String>,
    ): Int =
        when (value) {
            in included -> Filter.TriState.STATE_INCLUDE
            in excluded -> Filter.TriState.STATE_EXCLUDE
            else -> Filter.TriState.STATE_IGNORE
        }

    // A plugin's option list is `[{label, value}]`; an option without a value cannot be sent back.
    private fun optionsOf(element: JsonElement?): List<Pair<String, String>> =
        (element as? JsonArray).orEmpty().mapNotNull { option ->
            val value = (option as? JsonObject)?.string(VALUE)

            value?.let { optionValue -> (option.string(LABEL) ?: optionValue) to optionValue }
        }

    private fun strings(element: JsonElement?): Set<String> =
        (element as? JsonArray).orEmpty().mapNotNullTo(mutableSetOf()) { item ->
            (item as? JsonPrimitive)?.contentOrNull
        }

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

    class Text(
        val key: String,
        name: String,
        state: String,
    ) : Filter.Text(name, state)

    class Switch(
        val key: String,
        name: String,
        state: Boolean,
    ) : Filter.CheckBox(name, state)

    class Picker(
        val key: String,
        name: String,
        options: List<Pair<String, String>>,
        state: Int,
    ) : Filter.Select<String>(name, options.map { option -> option.first }.toTypedArray(), state) {
        val optionValues: List<String> = options.map { option -> option.second }
    }

    class Option(
        val value: String,
        name: String,
        isChecked: Boolean,
    ) : Filter.CheckBox(name, isChecked)

    class CheckboxGroup(
        val key: String,
        name: String,
        state: List<Option>,
    ) : Filter.Group<Option>(name, state) {
        fun checkedValues(): List<String> = state.filter { option -> option.state }.map { option -> option.value }
    }

    class ExcludableOption(
        val value: String,
        name: String,
        state: Int,
    ) : Filter.TriState(name, state)

    class ExcludableGroup(
        val key: String,
        name: String,
        state: List<ExcludableOption>,
    ) : Filter.Group<ExcludableOption>(name, state) {
        fun json(): JsonObject =
            buildJsonObject {
                put(key = INCLUDE, element = JsonArray(valuesIn(Filter.TriState.STATE_INCLUDE).map(::JsonPrimitive)))
                put(key = EXCLUDE, element = JsonArray(valuesIn(Filter.TriState.STATE_EXCLUDE).map(::JsonPrimitive)))
            }

        private fun valuesIn(wanted: Int): List<String> =
            state.filter { option -> option.state == wanted }.map { option -> option.value }
    }
}
