package eu.kanade.tachiyomi.network

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class NetworkConfigTest {
    @Test
    fun `defaults match the J2K network settings`() {
        val config = object : NetworkConfig {}

        assertEquals(-1, config.dohProvider)
        assertEquals(NetworkHelper.DEFAULT_USER_AGENT, config.defaultUserAgent)
        assertFalse(config.isFlareSolverrEnabled)
        assertEquals("http://localhost:8191", config.flareSolverrUrl)
        assertEquals(60, config.flareSolverrTimeoutSeconds)
        assertEquals(30, config.connectTimeoutSeconds)
        assertEquals(30, config.readTimeoutSeconds)
        assertEquals(120, config.callTimeoutSeconds)
        assertEquals(5L * 1024 * 1024, config.cacheSizeBytes)
    }
}
