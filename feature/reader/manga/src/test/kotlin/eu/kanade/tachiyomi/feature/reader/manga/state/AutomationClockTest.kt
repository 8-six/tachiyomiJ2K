package eu.kanade.tachiyomi.feature.reader.manga.state

import org.junit.Assert.assertEquals
import org.junit.Test

class AutomationClockTest {
    private val config = AutomationConfig(scrollPixelsPerSecond = 100f, flipIntervalMillis = 5_000L, limitMillis = 0L)

    @Test
    fun `a strip scrolls whole pixels and keeps the rest for the next frame`() {
        val first = AutomationClock().advance(frameMillis = 16L, config = config, canScroll = true)
        val second = first.clock.advance(frameMillis = 16L, config = config, canScroll = true)

        assertEquals(AutomationStep.Scroll(1f), first.step)
        assertEquals(0.6f, first.clock.carry, 0.001f)
        assertEquals(AutomationStep.Scroll(2f), second.step)
        assertEquals(0.2f, second.clock.carry, 0.001f)
    }

    @Test
    fun `a frame below one pixel waits`() {
        val tick = AutomationClock().advance(frameMillis = 5L, config = config, canScroll = true)

        assertEquals(AutomationStep.Wait, tick.step)
        assertEquals(0.5f, tick.clock.carry, 0.001f)
    }

    @Test
    fun `a pager turns on the flip interval and starts counting again`() {
        val waiting = AutomationClock().advance(frameMillis = 4_999L, config = config, canScroll = false)
        val flipped = waiting.clock.advance(frameMillis = 1L, config = config, canScroll = false)

        assertEquals(AutomationStep.Wait, waiting.step)
        assertEquals(AutomationStep.Flip, flipped.step)
        assertEquals(0L, flipped.clock.sinceFlipMillis)
    }

    @Test
    fun `scrolling resets the flip wait so a strip turns only after it stops scrolling`() {
        val waited = AutomationClock().advance(frameMillis = 4_000L, config = config, canScroll = false)
        val scrolled = waited.clock.advance(frameMillis = 16L, config = config, canScroll = true)
        val after = scrolled.clock.advance(frameMillis = 4_000L, config = config, canScroll = false)

        assertEquals(0L, scrolled.clock.sinceFlipMillis)
        assertEquals(AutomationStep.Wait, after.step)
    }

    @Test
    fun `the duration limit stops automation and zero means no limit`() {
        val limited = config.copy(limitMillis = 60_000L)
        val running =
            AutomationClock(runMillis = 59_000L).advance(frameMillis = 999L, config = limited, canScroll = true)
        val stopped = running.clock.advance(frameMillis = 1L, config = limited, canScroll = true)
        val unlimited =
            AutomationClock(runMillis = 600_000L).advance(frameMillis = 16L, config = config, canScroll = false)

        assertEquals(AutomationStep.Scroll(99f), running.step)
        assertEquals(AutomationStep.Stop, stopped.step)
        assertEquals(AutomationStep.Wait, unlimited.step)
    }

    @Test
    fun `the config converts J2K's speed steps, seconds and minutes`() {
        val settings = MangaReaderSettings(autoScrollSpeed = 5, autoFlipInterval = 0, automationDuration = 2)
        val converted = AutomationConfig.from(settings = settings, density = 2f)

        assertEquals(
            AutomationConfig(scrollPixelsPerSecond = 200f, flipIntervalMillis = 1_000L, limitMillis = 120_000L),
            converted,
        )
    }
}
