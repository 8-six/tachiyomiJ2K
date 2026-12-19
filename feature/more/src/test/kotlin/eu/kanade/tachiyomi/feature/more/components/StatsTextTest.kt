package eu.kanade.tachiyomi.feature.more.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StatsTextTest {
    @Test
    fun `read duration uses j2k short units and drops zero parts`() {
        assertEquals("0", durationText(0L))
        assertEquals("45s", durationText(45_000L))
        assertEquals("2min", durationText(120_000L))
        assertEquals("1h 40min", durationText(6_000_000L))
        assertEquals("1d", durationText(86_400_000L))
        assertEquals("1d 2h", durationText(93_600_000L))
    }
}
