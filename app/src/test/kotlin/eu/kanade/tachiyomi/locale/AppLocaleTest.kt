package eu.kanade.tachiyomi.locale

import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.res.Resources
import android.os.LocaleList
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AppLocaleTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private lateinit var manager: LocaleManager
    private lateinit var store: AndroidPreferenceStore

    @Before
    fun resetLocaleState() {
        manager = checkNotNull(context.getSystemService(LocaleManager::class.java))
        store = AndroidPreferenceStore(context)
        manager.applicationLocales = LocaleList.getEmptyLocaleList()
        preference().delete()
        lastSynced().delete()
    }

    @After
    fun clearLanguage() {
        manager.applicationLocales = LocaleList.getEmptyLocaleList()
        preference().delete()
        lastSynced().delete()
    }

    @Test
    fun `stored language reads the J2K app_language key`() {
        assertEquals("", AppLocale.storedLanguage(context))

        preference().set("pt-BR")

        assertEquals("pt-BR", AppLocale.storedLanguage(context))
    }

    @Test
    fun `last synced language uses its own Tachi key outside app_language`() {
        assertEquals("app_language_last_synced", LAST_SYNCED_LANGUAGE_KEY)
        assertNull(storedLastSynced())

        preference().set("pt-BR")

        assertNull(storedLastSynced())
        assertEquals("pt-BR", AppLocale.storedLanguage(context))
    }

    @Test
    fun `platform locale list uses empty for system and lower API levels`() {
        assertEquals("", AppLocale.platformLocaleList(AppLanguage.SYSTEM, sdkInt = 36).toLanguageTags())
        assertEquals("", AppLocale.platformLocaleList(AppLanguage.ENGLISH, sdkInt = 32).toLanguageTags())
        assertEquals("en", AppLocale.platformLocaleList(AppLanguage.ENGLISH, sdkInt = 36).toLanguageTags())
        assertEquals("pt-BR", AppLocale.platformLocaleList(AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33).toLanguageTags())
        assertEquals("", AppLocale.platformLocaleList(AppLanguage.SYSTEM, sdkInt = 33).toLanguageTags())
    }

    @Test
    fun `configuration override applies supported languages below API 33`() {
        val base = context
        val baseLocale = base.resources.configuration.locales[0]
        val ptContext = AppLocale.localizedContext(base, "pt-BR", sdkInt = 32)
        val enContext = AppLocale.localizedContext(base, "en", sdkInt = 32)
        val systemContext = AppLocale.localizedContext(base, "", sdkInt = 32)
        val unsupportedContext = AppLocale.localizedContext(base, "fr", sdkInt = 32)

        assertEquals(
            "pt-BR",
            ptContext.resources.configuration.locales[0]
                .toLanguageTag(),
        )
        assertEquals(
            "en",
            enContext.resources.configuration.locales[0]
                .toLanguageTag(),
        )
        assertEquals(baseLocale, systemContext.resources.configuration.locales[0])
        assertEquals(baseLocale, unsupportedContext.resources.configuration.locales[0])
        assertEquals(base, AppLocale.localizedContext(base, "pt-BR", sdkInt = 33))
    }

    @Test
    fun `wrap base context waits for the platform locale manager on API 33 and above`() {
        preference().set("pt-BR")

        assertEquals(context, AppLocale.wrapBaseContext(context))
    }

    @Test
    fun `recreation is required up to API 32`() {
        assertTrue(AppLocale.requiresRecreate(sdkInt = 29))
        assertTrue(AppLocale.requiresRecreate(sdkInt = 32))
        assertFalse(AppLocale.requiresRecreate(sdkInt = 33))
        assertFalse(AppLocale.requiresRecreate(sdkInt = 36))
    }

    @Test
    fun `needs recreate compares the current locale with the desired language or system`() {
        val base = context
        val baseLocale = base.resources.configuration.locales[0]
        val systemLocale = Resources.getSystem().configuration.locales[0]
        val ptContext = AppLocale.localizedContext(base, "pt-BR", sdkInt = 32)
        val enContext = AppLocale.localizedContext(base, "en", sdkInt = 32)

        assertFalse(AppLocale.needsRecreate(ptContext, AppLanguage.PORTUGUESE_BRAZIL))
        assertTrue(AppLocale.needsRecreate(ptContext, AppLanguage.ENGLISH))
        assertFalse(AppLocale.needsRecreate(enContext, AppLanguage.ENGLISH))
        assertTrue(AppLocale.needsRecreate(enContext, AppLanguage.PORTUGUESE_BRAZIL))
        assertFalse(AppLocale.needsRecreate(base, AppLanguage.SYSTEM))

        if (systemLocale.language != "pt") {
            assertTrue(AppLocale.needsRecreate(ptContext, AppLanguage.SYSTEM))
        }

        val localizedEn = AppLocale.localizedContext(base, "en", sdkInt = 32)

        assertEquals(
            baseLocale.language,
            localizedEn.resources.configuration.locales[0]
                .language,
        )
    }

    @Test
    fun `platform locale sync sets and clears application locales on API 33 and above`() {
        preference().set("pt-BR")

        assertTrue(AppLocale.syncPlatformLocale(context, sdkInt = 33))
        assertEquals("pt-BR", manager.applicationLocales.toLanguageTags())
        assertEquals("pt-BR", AppLocale.storedLanguage(context))
        assertEquals("pt-BR", storedLastSynced())
        assertFalse(AppLocale.syncPlatformLocale(context, sdkInt = 33))

        preference().set("")

        assertTrue(AppLocale.syncPlatformLocale(context, sdkInt = 33))
        assertEquals("", manager.applicationLocales.toLanguageTags())
        assertEquals("", AppLocale.storedLanguage(context))
        assertEquals("", storedLastSynced())
        assertFalse(AppLocale.syncPlatformLocale(context, sdkInt = 33))
        assertFalse(AppLocale.syncPlatformLocale(context, sdkInt = 32))
    }

    @Test
    fun `explicit platform locale and system preference keep the platform choice`() {
        manager.applicationLocales = LocaleList.forLanguageTags("en")

        assertTrue(AppLocale.syncPlatformLocale(context, sdkInt = 33))
        assertEquals("en", manager.applicationLocales.toLanguageTags())
        assertEquals("en", AppLocale.storedLanguage(context))
        assertEquals("en", storedLastSynced())
        assertFalse(AppLocale.syncPlatformLocale(context, sdkInt = 33))
    }

    @Test
    fun `explicit platform locale wins over a different stored preference at startup`() {
        preference().set("pt-BR")
        manager.applicationLocales = LocaleList.forLanguageTags("en")

        assertTrue(AppLocale.apply(context, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))

        assertEquals("en", manager.applicationLocales.toLanguageTags())
        assertEquals("en", AppLocale.storedLanguage(context))
        assertEquals("en", storedLastSynced())
        assertFalse(AppLocale.apply(context, AppLanguage.ENGLISH, sdkInt = 33))
    }

    @Test
    fun `new language chosen in the app survives recreation before apply`() {
        manager.applicationLocales = LocaleList.forLanguageTags("en")
        preference().set("en")

        assertTrue(AppLocale.apply(context, AppLanguage.ENGLISH, sdkInt = 33))
        assertEquals("en", storedLastSynced())
        assertFalse(AppLocale.apply(context, AppLanguage.ENGLISH, sdkInt = 33))

        preference().set("pt-BR")

        assertTrue(AppLocale.apply(context, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))
        assertEquals("pt-BR", manager.applicationLocales.toLanguageTags())
        assertEquals("pt-BR", AppLocale.storedLanguage(context))
        assertEquals("pt-BR", storedLastSynced())
        assertFalse(AppLocale.apply(context, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))
    }

    @Test
    fun `android platform language change while the app is open is applied to preference`() {
        preference().set("en")

        assertTrue(AppLocale.apply(context, AppLanguage.ENGLISH, sdkInt = 33))
        assertEquals("en", manager.applicationLocales.toLanguageTags())

        manager.applicationLocales = LocaleList.forLanguageTags("pt-BR")

        assertTrue(AppLocale.apply(context, AppLanguage.ENGLISH, sdkInt = 33))
        assertEquals("pt-BR", manager.applicationLocales.toLanguageTags())
        assertEquals("pt-BR", AppLocale.storedLanguage(context))
        assertEquals("pt-BR", storedLastSynced())
        assertFalse(AppLocale.apply(context, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))
    }

    @Test
    fun `android language returning to system default is applied to preference`() {
        preference().set("pt-BR")

        assertTrue(AppLocale.apply(context, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))
        assertEquals("pt-BR", manager.applicationLocales.toLanguageTags())

        manager.applicationLocales = LocaleList.getEmptyLocaleList()

        assertTrue(AppLocale.apply(context, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))
        assertEquals("", manager.applicationLocales.toLanguageTags())
        assertEquals("", AppLocale.storedLanguage(context))
        assertEquals("", storedLastSynced())
        assertFalse(AppLocale.apply(context, AppLanguage.SYSTEM, sdkInt = 33))
    }

    @Test
    fun `backup restore of app language is applied to the platform`() {
        preference().set("en")

        assertTrue(AppLocale.apply(context, AppLanguage.ENGLISH, sdkInt = 33))
        assertEquals("en", storedLastSynced())

        preference().set("pt-BR")

        assertTrue(AppLocale.apply(context, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))
        assertEquals("pt-BR", manager.applicationLocales.toLanguageTags())
        assertEquals("pt-BR", AppLocale.storedLanguage(context))
        assertEquals("pt-BR", storedLastSynced())
        assertFalse(AppLocale.apply(context, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))
    }

    @Test
    fun `empty platform applies an explicit stored preference`() {
        preference().set("pt-BR")

        assertTrue(AppLocale.apply(context, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))

        assertEquals("pt-BR", manager.applicationLocales.toLanguageTags())
        assertEquals("pt-BR", AppLocale.storedLanguage(context))
        assertEquals("pt-BR", storedLastSynced())
        assertFalse(AppLocale.apply(context, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))
    }

    @Test
    fun `empty platform locale follows the system default`() {
        assertTrue(AppLocale.apply(context, AppLanguage.SYSTEM, sdkInt = 33))

        assertEquals("", manager.applicationLocales.toLanguageTags())
        assertEquals("", AppLocale.storedLanguage(context))
        assertEquals("", storedLastSynced())
        assertFalse(AppLocale.apply(context, AppLanguage.SYSTEM, sdkInt = 33))
    }

    @Test
    fun `changing the language from the app updates stored preference and platform`() {
        assertTrue(AppLocale.syncPlatformLocale(context, sdkInt = 33))
        assertFalse(AppLocale.syncPlatformLocale(context, sdkInt = 33))

        manager.applicationLocales = LocaleList.forLanguageTags("en")

        assertTrue(AppLocale.syncPlatformLocale(context, sdkInt = 33))
        assertEquals("en", AppLocale.storedLanguage(context))
        assertEquals("en", storedLastSynced())

        preference().set("pt-BR")

        assertTrue(AppLocale.syncPlatformLocale(context, sdkInt = 33))
        assertEquals("pt-BR", manager.applicationLocales.toLanguageTags())
        assertEquals("pt-BR", AppLocale.storedLanguage(context))
        assertEquals("pt-BR", storedLastSynced())

        preference().set("")

        assertTrue(AppLocale.syncPlatformLocale(context, sdkInt = 33))
        assertEquals("", manager.applicationLocales.toLanguageTags())
        assertEquals("", AppLocale.storedLanguage(context))
        assertEquals("", storedLastSynced())
        assertFalse(AppLocale.syncPlatformLocale(context, sdkInt = 33))
    }

    @Test
    fun `apply reads stored preference rather than the passed view model language`() {
        preference().set("pt-BR")

        assertTrue(AppLocale.apply(context, AppLanguage.ENGLISH, sdkInt = 33))

        assertEquals("pt-BR", manager.applicationLocales.toLanguageTags())
        assertEquals("pt-BR", AppLocale.storedLanguage(context))
        assertEquals("pt-BR", storedLastSynced())
        assertFalse(AppLocale.apply(context, AppLanguage.ENGLISH, sdkInt = 33))
    }

    @Test
    fun `second apply performs no writes`() {
        preference().set("pt-BR")
        val countingPreferences =
            CountingSharedPreferences(
                context.getSharedPreferences(
                    "${context.packageName}_preferences",
                    Context.MODE_PRIVATE,
                ),
            )
        val countingContext = CountingContext(base = context, preferences = countingPreferences)

        assertTrue(AppLocale.apply(countingContext, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))
        assertTrue(countingPreferences.edits > 0)
        val editsAfterFirstApply = countingPreferences.edits

        assertFalse(AppLocale.apply(countingContext, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))
        assertEquals(editsAfterFirstApply, countingPreferences.edits)
        assertEquals("pt-BR", manager.applicationLocales.toLanguageTags())
        assertEquals("pt-BR", storedLastSynced())
    }

    @Test
    fun `unsupported platform language does not overwrite preference or cycle`() {
        manager.applicationLocales = LocaleList.forLanguageTags("fr")
        preference().set("pt-BR")

        assertTrue(AppLocale.apply(context, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))
        assertEquals("fr", manager.applicationLocales.toLanguageTags())
        assertEquals("pt-BR", AppLocale.storedLanguage(context))
        assertEquals("pt-BR", storedLastSynced())
        assertFalse(AppLocale.apply(context, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))

        preference().set("en")

        assertTrue(AppLocale.apply(context, AppLanguage.ENGLISH, sdkInt = 33))
        assertEquals("en", manager.applicationLocales.toLanguageTags())
        assertEquals("en", AppLocale.storedLanguage(context))
        assertEquals("en", storedLastSynced())
        assertFalse(AppLocale.apply(context, AppLanguage.ENGLISH, sdkInt = 33))
    }

    @Test
    fun `unsupported platform set after a baseline is left untouched until the app changes language`() {
        preference().set("pt-BR")
        assertTrue(AppLocale.apply(context, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))
        manager.applicationLocales = LocaleList.forLanguageTags("fr")

        assertFalse(AppLocale.apply(context, AppLanguage.PORTUGUESE_BRAZIL, sdkInt = 33))
        assertEquals("fr", manager.applicationLocales.toLanguageTags())
        assertEquals("pt-BR", AppLocale.storedLanguage(context))
        assertEquals("pt-BR", storedLastSynced())

        preference().set("en")

        assertTrue(AppLocale.apply(context, AppLanguage.ENGLISH, sdkInt = 33))
        assertEquals("en", manager.applicationLocales.toLanguageTags())
        assertEquals("en", AppLocale.storedLanguage(context))
        assertEquals("en", storedLastSynced())
    }

    private fun preference() = store.getString(key = PreferenceKeys.APP_LANGUAGE, defaultValue = "")

    private fun lastSynced() = store.getString(key = LAST_SYNCED_LANGUAGE_KEY, defaultValue = "")

    private fun storedLastSynced(): String? =
        if (store.getAll().containsKey(LAST_SYNCED_LANGUAGE_KEY)) {
            lastSynced().get()
        } else {
            null
        }

    private class CountingSharedPreferences(
        private val delegate: SharedPreferences,
    ) : SharedPreferences by delegate {
        var edits: Int = 0
            private set

        override fun edit(): SharedPreferences.Editor {
            edits += 1

            return delegate.edit()
        }
    }

    private class CountingContext(
        base: Context,
        private val preferences: SharedPreferences,
    ) : ContextWrapper(base) {
        override fun getSharedPreferences(
            name: String?,
            mode: Int,
        ): SharedPreferences = preferences
    }
}
