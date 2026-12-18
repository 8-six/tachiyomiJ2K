package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class NovelReaderSettingsExtrasTest {
    private val seriesKey = "7_/work"

    @Test
    fun `paragraph spacing, fullscreen and the default rotation are read from J2K's keys`() {
        val store = FakePreferenceStore()
        val preferences = testPreferences(store)

        store.put(key = "novel_paragraph_spacing_tenths", value = 99)
        store.put(key = "fullscreen", value = false)
        store.put(key = "pref_default_orientation_type_key", value = ReaderOrientation.LOCKED_LANDSCAPE.flagValue)

        val settings = NovelReaderSettings.read(preferences, seriesKey)

        assertEquals(NovelReaderSettings.ParagraphSpacings.last, settings.paragraphSpacingTenths)
        assertEquals(false, settings.isFullscreen)
        assertEquals(ReaderOrientation.LOCKED_LANDSCAPE, settings.orientation)
        assertEquals(
            ReaderOrientation.PORTRAIT,
            settings.copy(seriesOrientation = ReaderOrientation.PORTRAIT).orientation,
        )
    }

    @Test
    fun `an imported font is stored with J2K's file prefix and read back over the bundled font`() {
        val store = FakePreferenceStore()
        val preferences = testPreferences(store)

        NovelReaderSettings(font = NovelFont.SERIF, importedFont = "My_Font.ttf").write(preferences, seriesKey)

        assertEquals("file:My_Font.ttf", preferences.novelFont().get())

        val read = NovelReaderSettings.read(preferences, seriesKey)

        assertEquals("My_Font.ttf", read.importedFont)
        assertEquals(NovelFont.SYSTEM, read.font)

        read.copy(font = NovelFont.NUNITO, importedFont = null).write(preferences, seriesKey)

        assertEquals("nunito", preferences.novelFont().get())
        assertNull(NovelReaderSettings.read(preferences, seriesKey).importedFont)
    }

    @Test
    fun `spacing and fullscreen are written back`() {
        val store = FakePreferenceStore()
        val preferences = testPreferences(store)

        NovelReaderSettings(paragraphSpacingTenths = 3, isFullscreen = false).write(preferences, seriesKey)

        val read = NovelReaderSettings.read(preferences, seriesKey)

        assertEquals(3, read.paragraphSpacingTenths)
        assertEquals(false, read.isFullscreen)
    }
}
