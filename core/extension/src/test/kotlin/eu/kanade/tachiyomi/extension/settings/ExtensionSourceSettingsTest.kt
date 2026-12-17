package eu.kanade.tachiyomi.extension.settings

import android.content.Context
import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.domain.browse.SourceSettingOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ExtensionSourceSettingsTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val settings = ExtensionSourceSettings(context)
    private val source = SettingsTestSource()

    @Test
    fun `the screen is flattened into rows with the values and summaries the source set`() {
        assertEquals(
            listOf(
                SourceSettingItem.Text(key = "#0", title = "Reading"),
                SourceSettingItem.Switch(key = SettingsTestSource.ACCOUNT, title = "Use account", isChecked = false),
                SourceSettingItem.EditText(
                    key = SettingsTestSource.TOKEN,
                    title = "Token",
                    text = "",
                    summary = "Sent with every request",
                    isEnabled = false,
                ),
                SourceSettingItem.Select(
                    key = SettingsTestSource.QUALITY,
                    title = "Quality",
                    options = QUALITIES,
                    value = "high",
                    summary = "Original",
                ),
                SourceSettingItem.MultiSelect(
                    key = SettingsTestSource.LANGUAGES,
                    title = "Languages",
                    options = LANGUAGES,
                    values = setOf("en"),
                ),
                SourceSettingItem
                    .Checkbox(key = SettingsTestSource.SPLIT, title = "Split tall images", isChecked = false),
            ),
            settings.items(source),
        )
    }

    @Test
    fun `changes are stored in the source's own preferences and update dependent rows`() {
        settings.apply(source, SourceSettingChange.Checked(key = SettingsTestSource.ACCOUNT, isChecked = true))
        settings.apply(source, SourceSettingChange.Selected(key = SettingsTestSource.QUALITY, value = "low"))
        settings
            .apply(
                source,
                SourceSettingChange.MultiSelected(key = SettingsTestSource.LANGUAGES, values = setOf("es", "xx")),
            )

        val items =
            settings.apply(source, SourceSettingChange.TextChanged(key = SettingsTestSource.TOKEN, text = "abc"))
        val stored = context.getSharedPreferences("source_42", Context.MODE_PRIVATE)

        assertTrue(stored.getBoolean(SettingsTestSource.ACCOUNT, false))
        assertEquals("low", stored.getString(SettingsTestSource.QUALITY, null))
        assertEquals(setOf("es"), stored.getStringSet(SettingsTestSource.LANGUAGES, null))
        assertEquals("abc", stored.getString(SettingsTestSource.TOKEN, null))
        assertTrue(items.first { item -> item.key == SettingsTestSource.TOKEN }.isEnabled)
        assertEquals("Data saver", items.first { item -> item.key == SettingsTestSource.QUALITY }.summary)
    }

    @Test
    fun `a value the source refuses and a change to a disabled row are not stored`() {
        source.refusedQuality = "low"

        settings.apply(source, SourceSettingChange.Selected(key = SettingsTestSource.QUALITY, value = "low"))
        settings.apply(source, SourceSettingChange.TextChanged(key = SettingsTestSource.TOKEN, text = "abc"))

        val stored = context.getSharedPreferences("source_42", Context.MODE_PRIVATE)

        // The list keeps its default, which the preference wrote when it was added to the screen.
        assertEquals("high", stored.getString(SettingsTestSource.QUALITY, null))
        assertFalse(stored.contains(SettingsTestSource.TOKEN))
    }

    @Test
    fun `a reloaded source gets a new screen that reads the stored values`() {
        settings.apply(source, SourceSettingChange.Checked(key = SettingsTestSource.SPLIT, isChecked = true))

        val reloaded = ExtensionSourceSettings(context).items(SettingsTestSource())

        assertEquals(
            SourceSettingItem.Checkbox(key = SettingsTestSource.SPLIT, title = "Split tall images", isChecked = true),
            reloaded.last(),
        )
    }

    private companion object {
        val QUALITIES =
            listOf(
                SourceSettingOption(label = "Original", value = "high"),
                SourceSettingOption(label = "Data saver", value = "low"),
            )
        val LANGUAGES =
            listOf(
                SourceSettingOption(label = "English", value = "en"),
                SourceSettingOption(label = "Spanish", value = "es"),
            )
    }
}
