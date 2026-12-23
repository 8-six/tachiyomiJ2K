package eu.kanade.tachiyomi.feature.reader.novel.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelReaderSettingsTest {
    private val seriesKey = "7_/work"

    @Test
    fun `defaults follow the stored preference defaults`() {
        val store = FakePreferenceStore()
        val settings = NovelReaderSettings.read(testPreferences(store, NovelReadingMode.CONTINUOUS), seriesKey)

        assertEquals(NovelReaderSettings(), settings)
        assertEquals(NovelReadingMode.CONTINUOUS, settings.readingMode)
    }

    @Test
    fun `stored values are read and coerced into their ranges`() {
        val store = FakePreferenceStore()
        val preferences = testPreferences(store, NovelReadingMode.PAGED)

        store.put(key = "novel_reading_mode_$seriesKey", value = 1)
        store.put(key = "novel_theme", value = 3)
        store.put(key = "novel_font", value = "serif")
        store.put(key = "novel_text_size_sp", value = 99)
        store.put(key = "novel_alignment", value = 3)

        val settings = NovelReaderSettings.read(preferences, seriesKey)

        assertEquals(NovelReadingMode.PAGED, settings.defaultReadingMode)
        assertEquals(NovelReadingMode.CHAPTER, settings.readingMode)
        assertEquals(NovelReaderTheme.DARK, settings.theme)
        assertEquals(NovelFont.SERIF, settings.font)
        assertEquals(NovelReaderSettings.TextSizes.last, settings.textSize)
        assertEquals(NovelTextAlign.JUSTIFY, settings.alignment)
    }

    @Test
    fun `writing stores only changed values and the series mode`() {
        val store = FakePreferenceStore()
        val preferences = testPreferences(store, NovelReadingMode.CONTINUOUS)
        val before = store.raw().keys

        NovelReaderSettings(
            seriesReadingMode = NovelReadingMode.PAGED,
            textSize = 22,
            alignment = NovelTextAlign.JUSTIFY,
        ).write(preferences, seriesKey)

        val written = store.raw().keys - before

        assertEquals(
            setOf("novel_reading_mode_$seriesKey", "novel_text_size_sp", "novel_alignment", "novel_justify"),
            written,
        )
        assertTrue(preferences.novelJustify().get())

        val read = NovelReaderSettings.read(preferences, seriesKey)

        assertEquals(NovelReadingMode.PAGED, read.readingMode)
        assertEquals(22, read.textSize)
    }

    @Test
    fun `the text and scroll controls of the sheet are stored`() {
        val preferences = testPreferences(FakePreferenceStore(), NovelReadingMode.CONTINUOUS)

        NovelReaderSettings(isHyphenated = false, isBionic = true, autoScrollSpeed = 7).write(preferences, seriesKey)

        assertEquals(false, preferences.novelHyphenation().get())
        assertEquals(true, preferences.novelBionicReading().get())
        assertEquals(7, preferences.novelAutoScrollSpeed().get())
    }

    @Test
    fun `the default series mode deletes the series key`() {
        val store = FakePreferenceStore()
        val preferences = testPreferences(store, NovelReadingMode.CHAPTER)

        store.put(key = "novel_reading_mode_$seriesKey", value = 2)
        NovelReaderSettings(defaultReadingMode = NovelReadingMode.CHAPTER).write(preferences, seriesKey)

        val read = NovelReaderSettings.read(preferences, seriesKey)

        assertFalse("novel_reading_mode_$seriesKey" in store.raw())
        assertNull(read.seriesReadingMode)
        assertEquals(NovelReadingMode.CHAPTER, read.readingMode)
    }

    @Test
    fun `unknown stored values fall back`() {
        assertEquals(NovelFont.SYSTEM, NovelFont.fromPreference("comic"))
        assertNull(NovelReadingMode.fromPreference(NovelReadingMode.SERIES_DEFAULT))
        assertEquals(NovelReaderTheme.APP, NovelReaderTheme.fromPreference(42))
        assertEquals(NovelTextAlign.LEFT, NovelTextAlign.fromPreference(42))
    }
}
