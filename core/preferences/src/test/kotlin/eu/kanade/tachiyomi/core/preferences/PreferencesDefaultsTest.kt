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
class PreferencesDefaultsTest {
    private lateinit var context: Context
    private lateinit var previousLocale: Locale
    private lateinit var store: AndroidPreferenceStore

    @Before
    fun setUp() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
        context = RuntimeEnvironment.getApplication()
        store = AndroidPreferenceStore(context.getSharedPreferences("preference_defaults_test", Context.MODE_PRIVATE))
        store.clear()
    }

    @After
    fun tearDown() {
        Locale.setDefault(previousLocale)
    }

    @Test
    fun `contextual defaults reproduce J2K paths user agent languages and beta flag`() {
        val preferences = Preferences(store, PreferenceDefaults(isDynamicColorAvailable = true))

        assertEquals(
            expectedJ2kDirectory(appName = "TachiyomiJ2K", directory = "backup"),
            preferences.backupsDirectory().get(),
        )
        assertEquals(
            expectedJ2kDirectory(appName = "TachiyomiJ2K", directory = "downloads"),
            preferences.downloadsDirectory().get(),
        )
        assertTrue(preferences.backupsDirectory().get().endsWith("/TachiyomiJ2K/backup"))
        assertTrue(preferences.downloadsDirectory().get().endsWith("/TachiyomiJ2K/downloads"))
        assertEquals(PreferenceDefaults.DEFAULT_USER_AGENT, preferences.defaultUserAgent().get())
        assertFalse(preferences.checkForBetas().get())
        assertTrue(preferences.checkForNightly().get())
        assertEquals(setOf("all", "en"), preferences.enabledLanguages().get())

        Locale.setDefault(Locale.forLanguageTag("pt-BR"))

        assertEquals(setOf("all", "en", "pt"), preferences.enabledLanguages().get())
    }

    @Test
    fun `theme defaults follow dynamic color availability`() {
        val dynamic = Preferences(store, PreferenceDefaults(isDynamicColorAvailable = true))

        assertEquals("MONET", dynamic.lightTheme().get())
        assertEquals("MONET", dynamic.darkTheme().get())

        val static = Preferences(store, PreferenceDefaults(isDynamicColorAvailable = false))

        assertEquals("DEFAULT", static.lightTheme().get())
        assertEquals("DEFAULT", static.darkTheme().get())

        static.darkTheme().set("YOTSUBA")

        assertEquals("YOTSUBA", store.getAll()["dark_theme"])
    }

    @Test
    fun `novel alignment default depends on novel justify`() {
        val preferences = Preferences(store, PreferenceDefaults(isDynamicColorAvailable = true))

        assertEquals(0, preferences.novelAlignment().defaultValue())
        assertEquals(0, preferences.novelAlignment().get())

        preferences.novelJustify().set(true)

        assertEquals(3, preferences.novelAlignment().defaultValue())
        assertEquals(3, preferences.novelAlignment().get())

        preferences.novelAlignment().set(1)

        assertEquals(1, preferences.novelAlignment().get())

        preferences.novelAlignment().delete()
        preferences.novelJustify().set(false)

        assertEquals(0, preferences.novelAlignment().get())
    }

    @Test
    fun `context constructor uses the app preference file and fixed J2K directories`() {
        AndroidPreferenceStore(context).clear()
        val applicationInfo = context.applicationInfo
        val originalLabel = applicationInfo.nonLocalizedLabel

        applicationInfo.nonLocalizedLabel = "Tachi Nightly"

        try {
            val preferences = Preferences(context)

            assertEquals(
                "Tachi Nightly",
                context.applicationInfo.loadLabel(context.packageManager).toString(),
            )
            preferences.startingTab().set(3)
            val appPreferences =
                context.getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE)

            assertEquals(3, appPreferences.getInt("starting_tab", -1))
            assertEquals(
                expectedJ2kDirectory(appName = "TachiyomiJ2K", directory = "backup"),
                preferences.backupsDirectory().get(),
            )
            assertEquals(
                expectedJ2kDirectory(appName = "TachiyomiJ2K", directory = "downloads"),
                preferences.downloadsDirectory().get(),
            )
            assertTrue(preferences.backupsDirectory().get().endsWith("/TachiyomiJ2K/backup"))
            assertTrue(preferences.downloadsDirectory().get().endsWith("/TachiyomiJ2K/downloads"))
            assertFalse(preferences.backupsDirectory().get().contains("/Tachi Nightly/"))
        } finally {
            applicationInfo.nonLocalizedLabel = originalLabel
            Preferences(context).clear()
        }
    }

    @Test
    fun `preferences facade snapshots and restores typed values`() {
        val preferences = Preferences(store, PreferenceDefaults(isDynamicColorAvailable = true))

        preferences.startingTab().set(3)
        preferences.defaultUserAgent().set("custom-agent")

        val snapshot = preferences.snapshot()

        preferences.clear()

        val report = preferences.restore(snapshot)

        assertEquals(setOf("starting_tab", "default_user_agent"), report.restoredKeys)
        assertTrue(report.ignored.isEmpty())
        assertEquals(3, preferences.startingTab().get())
        assertEquals("custom-agent", preferences.defaultUserAgent().get())
    }
}
