package eu.kanade.tachiyomi.novel.plugins

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.TimeZone

class NovelDatesTest {
    @Test
    fun `dates in the shapes plugins use`() {
        val utc = TimeZone.getDefault()

        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))

        try {
            assertEquals(1_704_067_200_000, NovelDates.parse("2024-01-01"))
            assertEquals(1_704_110_400_000, NovelDates.parse("2024-01-01T12:00:00Z"))
            assertEquals(1_704_067_200_000, NovelDates.parse("January 1, 2024"))
            assertEquals(1_704_067_200_000, NovelDates.parse("01/01/2024"))
            assertEquals(1_704_067_200_000, NovelDates.parse("1704067200"))
            val now = 1_704_067_200_000

            assertEquals(now - 2 * 86_400_000L, NovelDates.parse("2 days ago", now))
            assertEquals(0L, NovelDates.parse("sometime"))
            assertEquals(0L, NovelDates.parse(null))
            assertEquals(0L, NovelDates.parse("999999999999999999999999 days ago", now))
            assertEquals(0L, NovelDates.parse("x".repeat(500)))
        } finally {
            TimeZone.setDefault(utc)
        }
    }
}
