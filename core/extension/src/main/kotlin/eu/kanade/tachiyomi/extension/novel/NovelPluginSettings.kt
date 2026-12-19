package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.domain.browse.SourceSettingOption
import eu.kanade.tachiyomi.novel.plugins.NovelPluginStorage
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.time.Instant

/**
 * An LNReader plugin's `pluginSettings` (`{key: {label, value, type?, options?}}`) as rows, stored where the plugin
 * reads them: `storage.get(key)` in its own storage, in the `{created, value}` envelope LNReader's `storage.set`
 * writes. Types are LNReader's: Text (the default), Switch, Select and CheckboxGroup; other types are left out.
 */
class NovelPluginSettings(
    private val storage: NovelPluginStorage,
    private val now: () -> Instant = Instant::now,
) {
    fun items(
        pluginId: String,
        settings: JsonObject,
    ): List<SourceSettingItem> =
        settings.mapNotNull { (key, definition) ->
            (definition as? JsonObject)?.let { setting ->
                item(key = key, setting = setting, stored = stored(pluginId, key))
            }
        }

    /** Stores [change] if [settings] declares its key with a matching type; returns whether it was stored. */
    fun store(
        pluginId: String,
        settings: JsonObject,
        change: SourceSettingChange,
    ): Boolean {
        val type = (settings[change.key] as? JsonObject)?.let(::typeOf)
        val value =
            when (change) {
                is SourceSettingChange.Checked -> {
                    JsonPrimitive(change.isChecked).takeIf { type == SWITCH }
                }

                is SourceSettingChange.Selected -> {
                    JsonPrimitive(change.value).takeIf { type == SELECT }
                }

                is SourceSettingChange.TextChanged -> {
                    JsonPrimitive(change.text).takeIf { type == TEXT }
                }

                is SourceSettingChange.MultiSelected -> {
                    JsonArray(change.values.sorted().map(::JsonPrimitive)).takeIf { type == CHECKBOX_GROUP }
                }
            }

        if (value == null) return false

        val envelope =
            buildJsonObject {
                put(key = CREATED, value = now().toString())
                put(key = VALUE, element = value)
            }

        storage.set(pluginId = pluginId, key = change.key, value = envelope.toString(), expires = 0)

        return true
    }

    private fun stored(
        pluginId: String,
        key: String,
    ): JsonElement? {
        val raw = storage.get(pluginId = pluginId, key = key) ?: return null

        return try {
            (Json.parseToJsonElement(raw) as? JsonObject)?.get(VALUE)
        } catch (_: SerializationException) {
            null
        }
    }

    private fun item(
        key: String,
        setting: JsonObject,
        stored: JsonElement?,
    ): SourceSettingItem? {
        val title = setting.string(LABEL) ?: key
        val value = stored ?: setting[VALUE]

        return when (typeOf(setting)) {
            TEXT -> {
                SourceSettingItem.EditText(key = key, title = title, text = value.text().orEmpty())
            }

            SWITCH -> {
                SourceSettingItem
                    .Switch(key = key, title = title, isChecked = (value as? JsonPrimitive)?.booleanOrNull == true)
            }

            SELECT -> {
                val options = options(setting)
                val selected = value.text()?.takeIf { text -> options.any { option -> option.value == text } }

                SourceSettingItem.Select(key = key, title = title, options = options, value = selected)
            }

            CHECKBOX_GROUP -> {
                val values = (value as? JsonArray).orEmpty().mapNotNullTo(LinkedHashSet()) { element -> element.text() }

                SourceSettingItem.MultiSelect(key = key, title = title, options = options(setting), values = values)
            }

            else -> {
                null
            }
        }
    }

    private fun options(setting: JsonObject): List<SourceSettingOption> =
        (setting[OPTIONS] as? JsonArray).orEmpty().mapNotNull { element ->
            val option = element as? JsonObject
            val value = option?.get(VALUE).text()

            if (option == null ||
                value == null
            ) {
                null
            } else {
                SourceSettingOption(label = option.string(LABEL) ?: value, value = value)
            }
        }

    private fun typeOf(setting: JsonObject): String = setting.string(TYPE) ?: TEXT

    private fun JsonObject.string(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull

    // Plugins may declare numbers as option values; they are compared and stored as text.
    private fun JsonElement?.text(): String? = (this as? JsonPrimitive)?.contentOrNull

    private companion object {
        const val LABEL = "label"
        const val VALUE = "value"
        const val TYPE = "type"
        const val OPTIONS = "options"
        const val CREATED = "created"
        const val TEXT = "Text"
        const val SWITCH = "Switch"
        const val SELECT = "Select"
        const val CHECKBOX_GROUP = "CheckboxGroup"
    }
}
