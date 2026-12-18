package eu.kanade.tachiyomi.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RestoreProgressThrottleTest {
    @Test
    fun `the first and last works always show and the rest at most once per interval`() {
        var now = 0L
        val throttle = RestoreProgressThrottle(intervalMillis = 100L, clock = { now })
        val shown = mutableListOf<Int>()

        for (done in 1..10) {
            now += 30L

            if (throttle.shouldShow(done = done, total = 10)) shown += done
        }

        // At 30 ms steps: work 1 at 30 ms, then work 5 at 150, work 9 at 270, and the last work.
        assertEquals(listOf(1, 5, 9, 10), shown)
    }

    @Test
    fun `a single work backup shows its only step`() {
        val throttle = RestoreProgressThrottle(intervalMillis = 100L, clock = { 0L })

        assertTrue(throttle.shouldShow(done = 1, total = 1))
    }
}
