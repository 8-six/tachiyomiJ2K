package eu.kanade.tachiyomi.core.preferences

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class PreferenceParityTest {
    private lateinit var context: Context
    private lateinit var previousLocale: Locale
    private lateinit var store: AndroidPreferenceStore
    private lateinit var defaults: PreferenceDefaults
    private lateinit var preferences: Preferences

    @Before
    fun setUp() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
        context = RuntimeEnvironment.getApplication()
        store = AndroidPreferenceStore(context.getSharedPreferences("preference_parity_test", Context.MODE_PRIVATE))
        store.clear()
        defaults = PreferenceDefaults(isDynamicColorAvailable = true)
        preferences = Preferences(store, defaults)
    }

    @After
    fun tearDown() {
        Locale.setDefault(previousLocale)
    }

    @Test
    fun `parity table covers every J2K key with exact key default and type`() {
        val constantKeys =
            PreferenceKeys::class.java
                .declaredFields
                .filter { it.type == String::class.java }
                .map { it.get(PreferenceKeys) as String }
                .toSet()

        assertEquals(146, constantKeys.size)

        for ((dynamicColor, expectedTheme) in listOf(true to "MONET", false to "DEFAULT")) {
            store.clear()
            val scenarioPreferences =
                Preferences(store, PreferenceDefaults(isDynamicColorAvailable = dynamicColor))
            val entries = j2kParityEntries(expectedTheme)

            assertEquals(281, entries.size)
            assertEquals(281, entries.map { it.key }.toSet().size)
            assertTrue(constantKeys.all { key -> entries.any { it.key == key } })

            for (entry in entries) {
                val expectedKey = entry.key.replace(oldValue = "<seriesKey>", newValue = "seriesKey")
                val preference = entry.getter(scenarioPreferences)

                assertEquals("key of ${entry.key}", expectedKey, preference.key())
                assertEquals("default of ${entry.key}", entry.defaultValue, preference.defaultValue())
                assertEquals("default read of ${entry.key}", entry.defaultValue, preference.get())
                assertType(entry, preference.defaultValue())
                assertEquals("privacy of ${entry.key}", entry.key.startsWith("__PRIVATE_"), preference.isPrivate)
            }
        }
    }

    @Test
    fun `theme and directory defaults use J2K literals`() {
        val dynamicPreferences = Preferences(store, PreferenceDefaults(isDynamicColorAvailable = true))
        val staticPreferences = Preferences(store, PreferenceDefaults(isDynamicColorAvailable = false))

        assertEquals("MONET", dynamicPreferences.lightTheme().defaultValue())
        assertEquals("MONET", dynamicPreferences.darkTheme().defaultValue())
        assertEquals("DEFAULT", staticPreferences.lightTheme().defaultValue())
        assertEquals("DEFAULT", staticPreferences.darkTheme().defaultValue())

        val backupDirectory = expectedJ2kDirectory(appName = "TachiyomiJ2K", directory = "backup")
        val downloadsDirectory = expectedJ2kDirectory(appName = "TachiyomiJ2K", directory = "downloads")

        assertEquals(backupDirectory, dynamicPreferences.backupsDirectory().defaultValue())
        assertEquals(downloadsDirectory, dynamicPreferences.downloadsDirectory().defaultValue())
        assertTrue(dynamicPreferences.backupsDirectory().defaultValue().endsWith("/TachiyomiJ2K/backup"))
        assertTrue(dynamicPreferences.downloadsDirectory().defaultValue().endsWith("/TachiyomiJ2K/downloads"))
    }

    @Test
    fun `every J2K key writes the expected raw SharedPreferences type`() {
        for (entry in j2kParityEntries(expectedThemeDefault = "MONET")) {
            val expectedKey = entry.key.replace(oldValue = "<seriesKey>", newValue = "seriesKey")
            val preference = entry.getter(preferences)
            val sample = sampleValue(entry)

            preference.setUnchecked(sample)

            val raw = store.getAll()[expectedKey]

            when (entry.type) {
                ParityType.BOOLEAN -> {
                    assertTrue("${entry.key} raw type", raw is Boolean)
                    assertEquals("${entry.key} raw value", sample, raw)
                }

                ParityType.INT -> {
                    assertTrue("${entry.key} raw type", raw is Int)
                    assertEquals("${entry.key} raw value", sample, raw)
                }

                ParityType.LONG -> {
                    assertTrue("${entry.key} raw type", raw is Long)
                    assertEquals("${entry.key} raw value", sample, raw)
                }

                ParityType.FLOAT -> {
                    assertTrue("${entry.key} raw type", raw is Float)
                    assertEquals("${entry.key} raw value", sample, raw)
                }

                ParityType.STRING -> {
                    assertTrue("${entry.key} raw type", raw is String)
                    assertEquals("${entry.key} raw value", sample, raw)
                }

                ParityType.STRING_SET -> {
                    assertTrue("${entry.key} raw type", raw is Set<*>)
                    assertEquals("${entry.key} raw value", sample, raw)
                }

                ParityType.ENUM -> {
                    assertTrue("${entry.key} raw type", raw is String)
                    assertEquals("${entry.key} raw value", (sample as Enum<*>).name, raw)
                }
            }
        }
    }

    @Test
    fun `enum preferences store enum names and invalid names fall back to defaults`() {
        preferences.secureScreen().set(PreferenceValues.SecureScreenMode.ALWAYS)
        preferences.flashColor().set(FlashColor.WHITE_BLACK)
        preferences.pagerNavInverted().set(TappingInvertMode.HORIZONTAL)
        preferences.webtoonNavInverted().set(TappingInvertMode.BOTH)
        preferences.webtoonReaderHideThreshold().set(PreferenceValues.ReaderHideThreshold.LOWEST)
        preferences.groupChaptersHistory().set(GroupType.ByDay)
        preferences.showRecentsDownloads().set(ShowRecentsDls.OnlyUnread)

        assertEquals("ALWAYS", store.getAll()["secure_screen_v2"])
        assertEquals("WHITE_BLACK", store.getAll()["pref_reader_flash_color"])
        assertEquals("HORIZONTAL", store.getAll()["reader_tapping_inverted"])
        assertEquals("BOTH", store.getAll()["reader_tapping_inverted_webtoon"])
        assertEquals("LOWEST", store.getAll()["reader_hide_threshold"])
        assertEquals("ByDay", store.getAll()["group_chapters_history_type"])
        assertEquals("OnlyUnread", store.getAll()["show_dls_in_recents"])

        store.getString(key = "secure_screen_v2").set("INVALID")
        store.getString(key = "pref_reader_flash_color").set("INVALID")
        store.getString(key = "reader_tapping_inverted").set("INVALID")
        store.getString(key = "reader_tapping_inverted_webtoon").set("INVALID")
        store.getString(key = "reader_hide_threshold").set("INVALID")
        store.getString(key = "group_chapters_history_type").set("INVALID")
        store.getString(key = "show_dls_in_recents").set("INVALID")

        assertEquals(PreferenceValues.SecureScreenMode.INCOGNITO, preferences.secureScreen().get())
        assertEquals(FlashColor.BLACK, preferences.flashColor().get())
        assertEquals(TappingInvertMode.NONE, preferences.pagerNavInverted().get())
        assertEquals(TappingInvertMode.NONE, preferences.webtoonNavInverted().get())
        assertEquals(PreferenceValues.ReaderHideThreshold.LOW, preferences.webtoonReaderHideThreshold().get())
        assertEquals(GroupType.ByWeek, preferences.groupChaptersHistory().get())
        assertEquals(ShowRecentsDls.All, preferences.showRecentsDownloads().get())
    }

    @Test
    fun `int backed enums keep J2K ordering values and fall back to the first entry`() {
        assertEquals(listOf(0, 1, 2, 3), InstalledExtensionsOrder.entries.map { it.value })
        assertEquals(InstalledExtensionsOrder.Name, InstalledExtensionsOrder.fromValue(-1))
        assertEquals(InstalledExtensionsOrder.Language, InstalledExtensionsOrder.fromValue(3))
        assertEquals(listOf(5, 13, 31, 47), PreferenceValues.ReaderHideThreshold.entries.map { it.threshold })
        assertEquals(listOf(0, 1, 2), PreferenceValues.MigrationSourceOrder.entries.map { it.value })
        assertEquals(
            PreferenceValues.MigrationSourceOrder.Alphabetically,
            PreferenceValues.MigrationSourceOrder.fromValue(99),
        )
        assertEquals(
            PreferenceValues.MigrationSourceOrder.Obsolete,
            PreferenceValues.MigrationSourceOrder.fromValue(2),
        )
    }

    @Test
    fun `app language uses the persisted app_language key`() {
        val preference = preferences.appLanguage()

        assertEquals("app_language", preference.key())
        assertEquals("", preference.get())

        preference.set("pt-BR")

        assertEquals("pt-BR", store.getAll()["app_language"])
        assertFalse(store.getAll().containsKey("language"))
        assertEquals("pt-BR", preference.get())
    }

    private fun assertType(
        entry: ParityEntry,
        value: Any?,
    ) {
        when (entry.type) {
            ParityType.BOOLEAN -> {
                assertTrue("${entry.key} type", value is Boolean)
            }

            ParityType.INT -> {
                assertTrue("${entry.key} type", value is Int)
            }

            ParityType.LONG -> {
                assertTrue("${entry.key} type", value is Long)
            }

            ParityType.FLOAT -> {
                assertTrue("${entry.key} type", value is Float)
            }

            ParityType.STRING -> {
                assertTrue("${entry.key} type", value is String)
            }

            ParityType.STRING_SET -> {
                assertTrue("${entry.key} type", value is Set<*>)
            }

            ParityType.ENUM -> {
                val enumValue = value as? Enum<*>

                assertTrue("${entry.key} type", enumValue != null)

                if (enumValue != null) {
                    assertEquals("${entry.key} enum type", entry.defaultValue::class, enumValue::class)
                }
            }
        }
    }

    private fun sampleValue(entry: ParityEntry): Any =
        when (entry.type) {
            ParityType.BOOLEAN -> true
            ParityType.INT -> 7
            ParityType.LONG -> 8L
            ParityType.FLOAT -> 2.5f
            ParityType.STRING -> "parity"
            ParityType.STRING_SET -> setOf("parity")
            ParityType.ENUM -> entry.defaultValue
        }

    @Suppress("UNCHECKED_CAST") // The parity table drives each preference with a value of its declared type.
    private fun Preference<*>.setUnchecked(value: Any) {
        (this as Preference<Any>).set(value)
    }
}
