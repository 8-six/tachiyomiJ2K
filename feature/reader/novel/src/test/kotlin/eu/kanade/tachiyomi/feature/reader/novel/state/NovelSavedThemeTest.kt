package eu.kanade.tachiyomi.feature.reader.novel.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelSavedThemeTest {
    private val seriesKey = "7_/work"
    private val sand = NovelSavedTheme(background = 0xFFF4ECD8.toInt(), text = 0)
    private val night = NovelSavedTheme(background = 0xFF101418.toInt(), text = 0xFFE0E0E0.toInt())

    @Test
    fun `entries use J2K's hex and text format and malformed ones are dropped`() {
        assertEquals("#F4ECD8:0", sand.preferenceValue)
        assertEquals(night, NovelSavedTheme.fromPreference(night.preferenceValue))
        assertEquals(sand, NovelSavedTheme.fromPreference("f4ecd8:0"))
        assertNull(NovelSavedTheme.fromPreference("#F4ECD8"))
        assertNull(NovelSavedTheme.fromPreference("#F4EC:0"))
        assertNull(NovelSavedTheme.fromPreference("#GGGGGG:0"))
        assertEquals(
            listOf(night, sand),
            NovelSavedTheme.fromPreferences(setOf(sand.preferenceValue, "junk", night.preferenceValue)),
        )
    }

    @Test
    fun `saved themes persist through the preference set`() {
        val store = FakePreferenceStore()
        val preferences = testPreferences(store)

        NovelReaderSettings(savedThemes = listOf(night, sand)).write(preferences, seriesKey)

        assertEquals(setOf("#101418:-2039584", "#F4ECD8:0"), preferences.novelSavedThemes().get())
        assertEquals(listOf(night, sand), NovelReaderSettings.read(preferences, seriesKey).savedThemes)
    }

    @Test
    fun `only the custom theme can be saved, once and below the cap`() {
        val custom =
            NovelReaderSettings(theme = NovelReaderTheme.CUSTOM, customBackground = sand.background, customText = 0)

        assertFalse(custom.copy(theme = NovelReaderTheme.DARK).isThemeSavable)
        assertTrue(custom.isThemeSavable)

        val saved = custom.withThemeSaved()

        assertEquals(listOf(sand), saved.savedThemes)
        assertTrue(saved.isShowing(sand))
        assertFalse(saved.isThemeSavable)
        assertSame(saved, saved.withThemeSaved())

        val full = custom.copy(savedThemes = List(NovelSavedTheme.MAX_SAVED) { index -> night.copy(text = index + 1) })

        assertFalse(full.isThemeSavable)
    }

    @Test
    fun `applying shows a saved theme as the custom theme and deleting removes it`() {
        val settings = NovelReaderSettings(savedThemes = listOf(night, sand))
        val applied = settings.withSavedThemeApplied(night)

        assertEquals(NovelReaderTheme.CUSTOM, applied.theme)
        assertEquals(night.background, applied.customBackground)
        assertEquals(night.text, applied.customText)
        assertTrue(applied.isShowing(night))
        assertEquals(listOf(sand), applied.withoutSavedTheme(night).savedThemes)
    }
}
