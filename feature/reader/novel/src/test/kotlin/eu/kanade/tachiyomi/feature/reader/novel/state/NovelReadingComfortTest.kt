package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelReadingComfortTest {
    private val seriesKey = "7_/work"
    private val loaded =
        NovelReaderUiState().reduce(
            NovelReaderEvent.ChapterLoaded(
                title = "Book",
                chapter = NovelChapterText(path = "/c1", title = "Chapter 1", text = "One.\n\nTwo."),
                initialOffset = 0L,
                hasPreviousChapter = false,
                hasNextChapter = true,
            ),
        )

    @Test
    fun `the comfort keys saved by the settings screen are read`() {
        val store = FakePreferenceStore()

        store.put(key = "novel_hyphenation", value = false)
        store.put(key = "novel_bionic_reading", value = true)
        store.put(key = "novel_auto_scroll_speed", value = 42)
        store.put(key = "novel_volume_keys", value = true)
        store.put(key = "novel_volume_keys_inverted", value = true)

        val settings = NovelReaderSettings.read(testPreferences(store, NovelReadingMode.CONTINUOUS), seriesKey)

        assertFalse(settings.isHyphenated)
        assertTrue(settings.isBionic)
        assertEquals(NovelReaderSettings.AutoScrollSpeeds.last, settings.autoScrollSpeed)
        assertTrue(settings.isVolumeKeys)
        assertTrue(settings.isVolumeKeysInverted)
    }

    @Test
    fun `the comfort keys keep J2K's defaults`() {
        val settings =
            NovelReaderSettings.read(testPreferences(FakePreferenceStore(), NovelReadingMode.PAGED), seriesKey)

        assertTrue(settings.isHyphenated)
        assertFalse(settings.isBionic)
        assertEquals(NovelReaderSettings.DEFAULT_AUTO_SCROLL_SPEED, settings.autoScrollSpeed)
        assertFalse(settings.isVolumeKeys)
    }

    @Test
    fun `volume keys move forward on down unless inverted, and are left alone when off or with the menu open`() {
        val on = NovelReaderSettings(isVolumeKeys = true)
        val inverted = on.copy(isVolumeKeysInverted = true)

        assertEquals(true, NovelVolumeKey.DOWN.isForward(on, isMenuVisible = false))
        assertEquals(false, NovelVolumeKey.UP.isForward(on, isMenuVisible = false))
        assertEquals(false, NovelVolumeKey.DOWN.isForward(inverted, isMenuVisible = false))
        assertEquals(true, NovelVolumeKey.UP.isForward(inverted, isMenuVisible = false))
        assertNull(NovelVolumeKey.DOWN.isForward(on, isMenuVisible = true))
        assertNull(NovelVolumeKey.DOWN.isForward(NovelReaderSettings(), isMenuVisible = false))
    }

    @Test
    fun `auto-scroll starts on a loaded chapter, hides the menu and stops on touch, keys, leaving and mode changes`() {
        val withMenu = loaded.reduce(NovelReaderEvent.MenuToggled)
        val running = withMenu.reduce(NovelReaderEvent.AutoScrollToggled)

        assertTrue(running.isAutoScrolling)
        assertFalse(running.isMenuVisible)
        assertFalse(running.reduce(NovelReaderEvent.AutoScrollToggled).isAutoScrolling)
        assertFalse(running.reduce(NovelReaderEvent.AutoScrollStopped).isAutoScrolling)
        assertFalse(running.reduce(NovelReaderEvent.PauseRequested).isAutoScrolling)
        assertFalse(running.reduce(NovelReaderEvent.PageTurnRequested(isForward = true)).isAutoScrolling)
        assertFalse(running.reduce(NovelReaderEvent.ReadingModeSelected(NovelReadingMode.PAGED)).isAutoScrolling)
    }

    @Test
    fun `auto-scroll goes on past the end of a chapter`() {
        val running = loaded.reduce(NovelReaderEvent.AutoScrollToggled)

        assertTrue(running.reduce(NovelReaderEvent.EndReached).isAutoScrolling)
    }

    @Test
    fun `auto-scroll does not start while loading or after an error`() {
        assertFalse(NovelReaderUiState().reduce(NovelReaderEvent.AutoScrollToggled).isAutoScrolling)

        val failed = loaded.reduce(NovelReaderEvent.LoadFailed(ReaderError.CONTENT_UNREADABLE))

        assertFalse(failed.reduce(NovelReaderEvent.AutoScrollToggled).isAutoScrolling)
    }

    @Test
    fun `each page turn gets a new id`() {
        val first = loaded.reduce(NovelReaderEvent.PageTurnRequested(isForward = true))
        val second = first.reduce(NovelReaderEvent.PageTurnRequested(isForward = false))

        assertEquals(NovelPageTurn(isForward = true, id = 1L), first.pageTurn)
        assertEquals(NovelPageTurn(isForward = false, id = 2L), second.pageTurn)
    }

    @Test
    fun `faster speeds scroll further and turn pages sooner`() {
        assertEquals(0.024f, NovelAutoScroll.pixelsPerMilli(speed = 4, density = 1f), 0.0001f)
        assertEquals(NovelAutoScroll.pixelsPerMilli(speed = 10, density = 1f), NovelAutoScroll.pixelsPerMilli(99, 1f))
        assertTrue(NovelAutoScroll.pageMillis(speed = 10) < NovelAutoScroll.pageMillis(speed = 1))
        assertEquals(30_000L, NovelAutoScroll.pageMillis(speed = 4))
    }
}
