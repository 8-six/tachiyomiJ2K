package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class DownloadConcurrencyTest {
    @Test
    fun `defaults and limits match J2K`() {
        val concurrency = DownloadConcurrency()

        assertEquals(5, concurrency.maxConcurrentSources)
        assertEquals(5, concurrency.maxConcurrentPages)
        assertEquals(1..10, DownloadConcurrency.SOURCE_LIMIT)
        assertEquals(1..15, DownloadConcurrency.PAGE_LIMIT)
    }

    @Test
    fun `rejects source and page limits outside the J2K ranges`() {
        assertThrows<IllegalArgumentException> { DownloadConcurrency(maxConcurrentSources = 0) }
        assertThrows<IllegalArgumentException> { DownloadConcurrency(maxConcurrentSources = 11) }
        assertThrows<IllegalArgumentException> { DownloadConcurrency(maxConcurrentPages = 0) }
        assertThrows<IllegalArgumentException> { DownloadConcurrency(maxConcurrentPages = 16) }
    }
}
