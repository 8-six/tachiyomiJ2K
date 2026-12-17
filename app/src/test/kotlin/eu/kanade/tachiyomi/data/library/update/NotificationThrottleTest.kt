package eu.kanade.tachiyomi.data.library.update

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NotificationThrottleTest {
    @Test
    fun `lets one call through per interval and starts over after a reset`() {
        var now = 0L
        val throttle = NotificationThrottle(intervalMillis = 500L, now = { now })
        val allowed = mutableListOf<Boolean>()

        allowed += throttle.allows()
        now = 499L
        allowed += throttle.allows()
        now = 500L
        allowed += throttle.allows()
        throttle.reset()
        allowed += throttle.allows()

        assertEquals(listOf(true, false, true, true), allowed)
    }
}
