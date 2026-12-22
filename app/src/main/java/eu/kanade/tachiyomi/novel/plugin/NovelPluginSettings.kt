package eu.kanade.tachiyomi.novel.plugin

import androidx.preference.EditTextPreference
import androidx.preference.ListPreference
import androidx.preference.MultiSelectListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceDataStore
import androidx.preference.PreferenceScreen
import androidx.preference.SwitchPreferenceCompat
import eu.kanade.tachiyomi.novel.runtime.NovelPluginStorage
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.time.Instant

// 8SIX -->

/**
 * LNReader `pluginSettings` (Text, Switch, Select, CheckboxGroup) as source preferences. Values live in the plugin's
 * `@libs/storage` under the setting key, in LNReader's item shape, so the plugin reads them with `storage.get(key)`.
 */
class NovelPluginSettings(
    private val pluginId: String,
    private val definitions: JsonObject?,
    private val storage: NovelPluginStorage,
) : PreferenceDataStore() {
    val isEmpty: Boolean get() = definitions.isNullOrEmpty()

    /** The stored value of [key], or its default. */
    fun value(key: String): JsonElement? =
        storage
            .get(pluginId, key)
            ?.let {
                runCatching {
                    kotlinx.serialization.json.Json
                        .parseToJsonElement(it)
                        .jsonObject["value"]
                }.getOrNull()
            }
            ?: (definitions?.get(key) as? JsonObject)?.get("value")

    fun set(
        key: String,
        value: JsonElement,
    ) {
        val item =
            buildJsonObject {
                put("created", Instant.now().toString())
                put("value", value)
            }
        storage.set(pluginId, key, item.toString(), 0)
    }

    override fun getBoolean(
        key: String,
        defValue: Boolean,
    ) = (value(key) as? JsonPrimitive)?.booleanOrNull ?: defValue

    override fun putBoolean(
        key: String,
        value: Boolean,
    ) = set(key, JsonPrimitive(value))

    override fun getString(
        key: String,
        defValue: String?,
    ) = (value(key) as? JsonPrimitive)?.contentOrNull ?: defValue

    override fun putString(
        key: String,
        value: String?,
    ) = set(key, JsonPrimitive(value.orEmpty()))

    override fun getStringSet(
        key: String,
        defValues: MutableSet<String>?,
    ): MutableSet<String>? = (value(key) as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }?.toMutableSet() ?: defValues

    override fun putStringSet(
        key: String,
        values: MutableSet<String>?,
    ) = set(key, JsonArray(values.orEmpty().map(::JsonPrimitive)))

    fun setupPreferenceScreen(screen: PreferenceScreen) {
        val context = screen.context
        definitions?.forEach { (key, element) ->
            val setting = element as? JsonObject ?: return@forEach
            val label = (setting["label"] as? JsonPrimitive)?.contentOrNull ?: key
            val options = (setting["options"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
            val labels = options.map { (it["label"] as? JsonPrimitive)?.contentOrNull.orEmpty() }.toTypedArray<CharSequence>()
            val values = options.map { (it["value"] as? JsonPrimitive)?.contentOrNull.orEmpty() }.toTypedArray<CharSequence>()
            val preference: Preference =
                when ((setting["type"] as? JsonPrimitive)?.contentOrNull) {
                    "Switch" -> SwitchPreferenceCompat(context)
                    "Select" ->
                        ListPreference(context).apply {
                            entries = labels
                            entryValues = values
                            dialogTitle = label
                            summary = "%s"
                        }
                    "CheckboxGroup" ->
                        MultiSelectListPreference(context).apply {
                            entries = labels
                            entryValues = values
                            dialogTitle = label
                        }
                    else ->
                        EditTextPreference(context).apply {
                            dialogTitle = label
                            summaryProvider = EditTextPreference.SimpleSummaryProvider.getInstance()
                        }
                }
            preference.preferenceDataStore = this
            preference.key = key
            preference.title = label
            preference.isIconSpaceReserved = false
            screen.addPreference(preference)
        }
    }
}
// 8SIX <--
