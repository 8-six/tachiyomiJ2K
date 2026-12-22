package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.feature.settings.SettingsSection
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SettingsSearchTest {
    private val language = entry(key = "app_language", title = "Language", breadcrumb = "General > Locale")
    private val dateFormat = entry(key = "app_date_format", title = "Date format", breadcrumb = "General > Locale")
    private val theme =
        entry(
            key = "pref_theme_dark_key",
            title = "Tema escuro",
            summary = "Usado quando o app está no modo escuro",
            breadcrumb = "Aparência > Tema do app",
        )
    private val index = listOf(language, dateFormat, theme)

    @Test
    fun `a blank query finds nothing`() {
        assertTrue(index.search("").isEmpty())
        assertTrue(index.search("   ").isEmpty())
    }

    @Test
    fun `matching ignores case and accents`() {
        assertEquals(listOf(theme), index.search("APARENCIA"))
        assertEquals(listOf(theme), index.search("está"))
        assertEquals(listOf(theme), index.search("esta"))
    }

    @Test
    fun `every word has to appear somewhere in the entry`() {
        assertEquals(listOf(dateFormat), index.search("format locale"))
        assertTrue(index.search("format theme").isEmpty())
    }

    @Test
    fun `breadcrumb and summary matches come after title matches`() {
        val generalLanguage = entry(key = "x", title = "Startup", summary = "Pick a language", breadcrumb = "General")

        assertEquals(listOf(language, generalLanguage), listOf(generalLanguage, language).search("language"))
    }

    @Test
    fun `entries keep their order within the same kind of match`() {
        assertEquals(listOf(language, dateFormat), index.search("locale"))
    }

    private fun entry(
        key: String,
        title: String,
        summary: String = "",
        breadcrumb: String,
    ) = SettingsSearchEntry(
        section = SettingsSection.APPEARANCE,
        key = key,
        title = title,
        summary = summary,
        breadcrumb = breadcrumb,
    )
}
