package eu.kanade.tachiyomi.core.ui.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs

class SteadyPaceTest {
    private class Run {
        val pace = SteadyPace(start = 0f)
        val frames = mutableListOf(0f)

        /** Lets [seconds] pass with [progress] as the last thing said. */
        fun wait(
            seconds: Double,
            progress: Float,
        ) {
            repeat((seconds * FRAMES).toInt()) {
                pace.advance(seconds = 1f / FRAMES, progress = progress)
                frames += pace.shown
            }
        }

        fun moves(from: Int = 0): List<Float> = frames.drop(from).zipWithNext { before, after -> after - before }
    }

    @Test
    fun `pages that end now and then draw a ring that never stops`() {
        val run = Run()

        repeat(PAGES) { page -> run.wait(seconds = 1.0, progress = page / PAGES.toFloat()) }

        // From the third page on the pace is known.
        val moves = run.moves(from = 3 * FRAMES)

        assertTrue(moves.all { move -> move > 0f }, "stopped at ${moves.indexOfFirst { it <= 0f }}")
        // No frame moves more than a few times the even pace of one page each second.
        assertTrue(moves.max() < 3f / PAGES / FRAMES, "jumped by ${moves.max()}")
    }

    @Test
    fun `small steps of a long chapter are not skipped`() {
        val run = Run()

        repeat(100) { page -> run.wait(seconds = 0.5, progress = page / 100f) }

        val moves = run.moves(from = 3 * FRAMES)

        assertTrue(moves.all { move -> move > 0f })
        assertTrue(moves.max() < 0.001f, "jumped by ${moves.max()}")
    }

    @Test
    fun `it waits before the next page instead of passing it`() {
        val run = Run()

        run.wait(seconds = 1.0, progress = 0f)
        run.wait(seconds = 1.0, progress = 0.2f)
        run.wait(seconds = 20.0, progress = 0.4f)

        assertTrue(run.pace.shown in 0.5f..<0.6f, "was ${run.pace.shown}")
        assertTrue(run.pace.isSettled)
    }

    @Test
    fun `pages that end together are caught up without a jump`() {
        val run = Run()

        repeat(5) { round -> run.wait(seconds = 3.0, progress = round * 0.15f) }

        assertTrue(run.moves().all { move -> move >= 0f })
        assertTrue(run.moves().max() < 0.005f, "jumped by ${run.moves().max()}")
    }

    @Test
    fun `the end is reached soon and exactly`() {
        val run = Run()

        run.wait(seconds = 1.0, progress = 0f)
        run.wait(seconds = 1.0, progress = 0.5f)
        run.wait(seconds = 0.8, progress = 1f)

        assertTrue(abs(1f - run.pace.shown) < 0.002f, "was ${run.pace.shown}")
        assertTrue(run.frames.all { frame -> frame <= 1f })
    }

    @Test
    fun `a download that starts over starts over on the screen`() {
        val run = Run()

        run.wait(seconds = 1.0, progress = 0.6f)
        run.wait(seconds = 0.1, progress = 0f)

        assertEquals(0f, run.pace.shown)
        assertTrue(run.pace.isSettled)
    }

    @Test
    fun `nothing runs until something is downloaded`() {
        val pace = SteadyPace(start = 0.3f)

        assertTrue(pace.isSettled)
        pace.advance(seconds = 0.5f, progress = 0.4f)
        assertFalse(pace.isSettled)
    }

    private companion object {
        const val FRAMES = 60
        const val PAGES = 28
    }
}
