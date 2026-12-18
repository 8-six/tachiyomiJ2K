package eu.kanade.tachiyomi.feature.more.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

class BuildTimeTest {
    @Test
    fun `a build without a stamp hides the row`() {
        assertNull(formatBuildTime("", ZoneOffset.UTC, Locale.US))
        assertNull(formatBuildTime("  ", ZoneOffset.UTC, Locale.US))
    }

    @Test
    fun `the UTC stamp shows in the reader's zone and locale`() {
        val formatted = formatBuildTime("2026-12-18T10:30Z", ZoneId.of("America/Sao_Paulo"), Locale.US)

        checkNotNull(formatted)
        assertTrue(formatted.startsWith("Dec 18, 2026"), formatted)
        assertTrue(formatted.contains("7:30"), formatted)
    }

    @Test
    fun `a stamp that does not parse shows as it is`() {
        assertEquals("yesterday", formatBuildTime("yesterday", ZoneOffset.UTC, Locale.US))
    }
}
