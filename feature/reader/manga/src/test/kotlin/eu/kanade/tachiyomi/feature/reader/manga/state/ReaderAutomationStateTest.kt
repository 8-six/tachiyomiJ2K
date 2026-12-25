package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.preferences.FlashColor
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderAutomationStateTest {
    private val loaded =
        MangaReaderUiState(
            isLoading = false,
            pages = listOf("1", "2", "3", "4"),
            hasNextChapter = true,
        )

    @Test
    fun `the toolbar button starts and stops automation on a loaded chapter only`() {
        val running = loaded.reduce(MangaReaderEvent.AutomationToggled)

        assertTrue(running.isAutomationRunning)
        assertFalse(running.reduce(MangaReaderEvent.AutomationToggled).isAutomationRunning)
        assertFalse(MangaReaderUiState().reduce(MangaReaderEvent.AutomationToggled).isAutomationRunning)
    }

    @Test
    fun `automation does not start at the end of the last chapter`() {
        val end = loaded.copy(hasNextChapter = false, shownTransition = TransitionSide.NEXT)

        assertTrue(end.isAtEndOfReader)
        assertFalse(end.reduce(MangaReaderEvent.AutomationToggled).isAutomationRunning)
        assertFalse(loaded.copy(shownTransition = TransitionSide.NEXT).isAtEndOfReader)
    }

    @Test
    fun `a touch or key, a new reading mode or a failure stops automation`() {
        val running = loaded.copy(isAutomationRunning = true)

        assertFalse(running.reduce(MangaReaderEvent.AutomationStopped).isAutomationRunning)
        assertFalse(running.reduce(MangaReaderEvent.ReadingModeSelected(ReadingMode.WEBTOON)).isAutomationRunning)
        assertFalse(running.reduce(MangaReaderEvent.LoadFailed(ReaderError.CONTENT_EMPTY)).isAutomationRunning)
    }

    @Test
    fun `a new chapter keeps automation running`() {
        val running = loaded.copy(isAutomationRunning = true)
        val next =
            running
                .reduce(MangaReaderEvent.Loading)
                .reduce(
                    MangaReaderEvent.ChapterLoaded(
                        title = "",
                        chapterTitle = "Chapter 2",
                        pages = listOf("1"),
                        page = 0,
                        hasPreviousChapter = true,
                        hasNextChapter = false,
                    ),
                )

        assertTrue(next.isAutomationRunning)
    }

    @Test
    fun `automation settings are clamped to J2K's ranges`() {
        val settings =
            loaded
                .reduce(MangaReaderEvent.AutomationSettingChanged(AutomationSettingChange.ScrollSpeed(99)))
                .reduce(MangaReaderEvent.AutomationSettingChanged(AutomationSettingChange.FlipInterval(0)))
                .reduce(MangaReaderEvent.AutomationSettingChanged(AutomationSettingChange.Duration(15)))
                .reduce(MangaReaderEvent.AutomationSettingChanged(AutomationSettingChange.FlashDuration(5)))
                .reduce(MangaReaderEvent.AutomationSettingChanged(AutomationSettingChange.Flash(FlashColor.WHITE)))
                .settings

        assertEquals(20, settings.autoScrollSpeed)
        assertEquals(1, settings.autoFlipInterval)
        assertEquals(15, settings.automationDuration)
        assertEquals(100, settings.flashDurationMillis)
        assertEquals(FlashColor.WHITE, settings.flashColor)
    }

    @Test
    fun `starting hands-free reading hides the menu`() {
        val running = loaded.copy(isMenuVisible = true).reduce(MangaReaderEvent.AutomationToggled)

        assertTrue(running.isAutomationRunning)
        assertFalse(running.isMenuVisible)
    }

    @Test
    fun `no flash while the page change flash is off`() {
        val turned = loaded.reduce(MangaReaderEvent.PageShown(1))

        assertNull(turned.flash)
        assertEquals(0, turned.flashCount)
    }

    @Test
    fun `the flash comes on the first page change and then every interval`() {
        val flashing =
            loaded.copy(
                settings =
                    MangaReaderSettings(
                        isFlashOnPageChange = true,
                        flashPageInterval = 2,
                        flashDurationMillis = 300,
                        flashColor = FlashColor.WHITE_BLACK,
                    ),
            )
        val first = flashing.reduce(MangaReaderEvent.PageShown(1))
        val second = first.reduce(MangaReaderEvent.PageShown(2))
        val third = second.reduce(MangaReaderEvent.PageShown(3))

        assertEquals(ReaderFlash(id = 1L, color = FlashColor.WHITE_BLACK, durationMillis = 300), first.flash)
        assertEquals(first.flash, second.flash)
        assertEquals(2L, third.flash?.id)
    }

    @Test
    fun `showing the same page again does not flash`() {
        val flashing = loaded.copy(settings = MangaReaderSettings(isFlashOnPageChange = true))

        assertNull(flashing.reduce(MangaReaderEvent.PageShown(0)).flash)
    }
}
