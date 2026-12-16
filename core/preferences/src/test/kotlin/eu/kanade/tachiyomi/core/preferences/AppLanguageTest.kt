package eu.kanade.tachiyomi.core.preferences

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.Locale

class AppLanguageTest {
    @Test
    fun `stored values map to supported languages and fall back to system`() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored(""))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromStored("en"))
        assertEquals(AppLanguage.PORTUGUESE_BRAZIL, AppLanguage.fromStored("pt-BR"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored("fr"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored("pt"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored("EN"))
    }

    @Test
    fun `system uses the device locale while explicit choices resolve their locale`() {
        assertNull(AppLanguage.localeFor(""))
        assertNull(AppLanguage.localeFor("fr"))
        assertEquals(Locale.forLanguageTag("en"), AppLanguage.localeFor("en"))
        assertEquals(Locale.forLanguageTag("pt-BR"), AppLanguage.localeFor("pt-BR"))
        assertEquals(emptyList<String>(), AppLanguage.localeTagsFor(AppLanguage.SYSTEM))
        assertEquals(listOf("en"), AppLanguage.localeTagsFor(AppLanguage.ENGLISH))
        assertEquals(listOf("pt-BR"), AppLanguage.localeTagsFor(AppLanguage.PORTUGUESE_BRAZIL))
    }

    @Test
    fun `unsupported stored values resolve to no locale override`() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored("es"))
        assertNull(AppLanguage.localeFor("es"))
    }
}
