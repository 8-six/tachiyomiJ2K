package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.domain.browse.SourceSettingOption
import eu.kanade.tachiyomi.novel.plugins.InMemoryNovelPluginStorage
import eu.kanade.tachiyomi.novel.plugins.NovelBytecodeCache
import eu.kanade.tachiyomi.novel.plugins.NovelJsContext
import eu.kanade.tachiyomi.novel.plugins.NovelJsHost
import eu.kanade.tachiyomi.novel.plugins.NovelNetworkPolicy
import eu.kanade.tachiyomi.novel.plugins.NovelPluginApi
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.time.Instant

class NovelPluginSettingsTest {
    private val storage = InMemoryNovelPluginStorage()
    private val settings = NovelPluginSettings(storage = storage, now = { Instant.parse(NOW) })

    @Test
    fun `the four LNReader types become rows with the plugin's defaults`() {
        assertEquals(
            listOf(
                SourceSettingItem.EditText(key = "user", title = "User", text = "guest"),
                SourceSettingItem.Switch(key = "hideLocked", title = "Hide locked", isChecked = true),
                SourceSettingItem.Select(key = "order", title = "Order", options = ORDER, value = "new"),
                SourceSettingItem.MultiSelect(key = "tags", title = "Tags", options = TAGS, values = setOf("a")),
            ),
            settings.items(pluginId = PLUGIN, settings = SETTINGS),
        )
    }

    @Test
    fun `a stored value is shown and written in the envelope the plugin's storage reads`() {
        assertTrue(settings.store(PLUGIN, SETTINGS, SourceSettingChange.Checked(key = "hideLocked", isChecked = false)))
        assertTrue(
            settings.store(PLUGIN, SETTINGS, SourceSettingChange.MultiSelected(key = "tags", values = setOf("b", "a"))),
        )

        assertEquals(
            """{"created":"$NOW","value":false}""",
            storage.get(pluginId = PLUGIN, key = "hideLocked"),
        )
        val items = settings.items(pluginId = PLUGIN, settings = SETTINGS)

        assertFalse(items.filterIsInstance<SourceSettingItem.Switch>().single().isChecked)
        assertEquals(setOf("a", "b"), items.filterIsInstance<SourceSettingItem.MultiSelect>().single().values)
    }

    @Test
    fun `a change of an undeclared key or of another type is not stored`() {
        assertFalse(settings.store(PLUGIN, SETTINGS, SourceSettingChange.TextChanged(key = "missing", text = "x")))
        assertFalse(settings.store(PLUGIN, SETTINGS, SourceSettingChange.TextChanged(key = "hideLocked", text = "x")))
        assertTrue(storage.keys(PLUGIN).isEmpty())
    }

    @Test
    fun `a select whose stored value is no longer offered shows none`() {
        settings.store(PLUGIN, SETTINGS, SourceSettingChange.Selected(key = "order", value = "old"))

        val order = settings.items(pluginId = PLUGIN, settings = SETTINGS)[2] as SourceSettingItem.Select

        assertEquals("old", order.value)

        val fewer =
            Json.parseToJsonElement("""{"order":{"label":"Order","value":"new","type":"Select","options":[]}}""")

        assertEquals(
            listOf<SourceSettingItem>(
                SourceSettingItem.Select(key = "order", title = "Order", options = emptyList(), value = null),
            ),
            settings.items(pluginId = PLUGIN, settings = fewer.jsonObject),
        )
    }

    @Test
    fun `the plugin reads the stored value through its own storage`() =
        // The runtime's load timeout must run on real time, which runTest would skip.
        runBlocking {
            settings.store(PLUGIN, SETTINGS, SourceSettingChange.TextChanged(key = "user", text = "reader"))
            settings.store(PLUGIN, SETTINGS, SourceSettingChange.Checked(key = "hideLocked", isChecked = false))

            val host =
                NovelJsHost(
                    pluginId = PLUGIN,
                    client = OkHttpClient(),
                    storage = storage,
                    networkPolicy = NovelNetworkPolicy.AllowAll,
                )
            val context =
                NovelJsContext.create(
                    pluginId = PLUGIN,
                    pluginCode = pluginCode(),
                    host = host,
                    bytecode = NovelBytecodeCache(null) { RUNTIME.readText() },
                )

            context.use { js ->
                val api = NovelPluginApi { method, args -> js.call(method, args) }

                assertEquals("reader|false", api.parseChapter("read"))
            }
        }

    private fun pluginCode(): String = requireNotNull(javaClass.getResource("/novel/settings-plugin.js")).readText()

    private companion object {
        const val PLUGIN = "demo"
        const val NOW = "2026-01-02T03:04:05Z"
        val RUNTIME = File("../../source-novel-plugins/src/main/assets/novel/runtime.js")
        val ORDER =
            listOf(SourceSettingOption(label = "New", value = "new"), SourceSettingOption(label = "Old", value = "old"))
        val TAGS = listOf(SourceSettingOption(label = "A", value = "a"), SourceSettingOption(label = "B", value = "b"))
        const val SETTINGS_JSON =
            """
                {
                  "user": {"label": "User", "value": "guest"},
                  "hideLocked": {"label": "Hide locked", "value": true, "type": "Switch"},
                  "order": {"label": "Order", "value": "new", "type": "Select",
                    "options": [{"label": "New", "value": "new"}, {"label": "Old", "value": "old"}]},
                  "tags": {"label": "Tags", "value": ["a"], "type": "CheckboxGroup",
                    "options": [{"label": "A", "value": "a"}, {"label": "B", "value": "b"}]},
                  "picker": {"label": "Unknown", "value": "x", "type": "Picker"}
                }
            """
        val SETTINGS: JsonObject = Json.parseToJsonElement(SETTINGS_JSON).jsonObject
    }
}
