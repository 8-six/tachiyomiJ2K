package eu.kanade.tachiyomi.core.preferences

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DynamicColorSupportTest {
    @Test
    fun `dynamic color is unavailable before api 31 even on allowlisted manufacturers`() {
        assertFalse(
            DynamicColorSupport.isAvailable(
                sdkInt = 30,
                manufacturer = "Google",
                brand = "asus",
                samsungOneUiVersion = 40_100L,
            ),
        )
    }

    @Test
    fun `dynamic color is available from api 33 on any device`() {
        assertTrue(
            DynamicColorSupport.isAvailable(
                sdkInt = 33,
                manufacturer = "Unknown",
                brand = "Unknown",
                samsungOneUiVersion = -1L,
            ),
        )
        assertTrue(
            DynamicColorSupport.isAvailable(
                sdkInt = 36,
                manufacturer = "Unknown",
                brand = "Unknown",
                samsungOneUiVersion = -1L,
            ),
        )
    }

    @Test
    fun `api 31 and 32 accept allowlisted manufacturers case insensitively`() {
        assertTrue(
            DynamicColorSupport.isAvailable(
                sdkInt = 31,
                manufacturer = "Google",
                brand = "Unknown",
                samsungOneUiVersion = -1L,
            ),
        )
        assertTrue(
            DynamicColorSupport.isAvailable(
                sdkInt = 32,
                manufacturer = "OnePlus",
                brand = "Unknown",
                samsungOneUiVersion = -1L,
            ),
        )
    }

    @Test
    fun `api 31 and 32 accept allowlisted brands when the manufacturer is unknown`() {
        assertTrue(
            DynamicColorSupport.isAvailable(
                sdkInt = 31,
                manufacturer = "Unknown",
                brand = "ASUS",
                samsungOneUiVersion = -1L,
            ),
        )
        assertTrue(
            DynamicColorSupport.isAvailable(
                sdkInt = 32,
                manufacturer = "Unknown",
                brand = "Jio",
                samsungOneUiVersion = -1L,
            ),
        )
    }

    @Test
    fun `api 31 and 32 reject devices outside the allowlist`() {
        assertFalse(
            DynamicColorSupport.isAvailable(
                sdkInt = 31,
                manufacturer = "Unknown",
                brand = "Unknown",
                samsungOneUiVersion = 40_100L,
            ),
        )
        assertFalse(
            DynamicColorSupport.isAvailable(
                sdkInt = 32,
                manufacturer = "Unknown",
                brand = "Unknown",
                samsungOneUiVersion = 40_100L,
            ),
        )
    }

    @Test
    fun `samsung on api 31 and 32 requires one ui 4_1 or newer`() {
        assertTrue(
            DynamicColorSupport.isAvailable(
                sdkInt = 31,
                manufacturer = "Samsung",
                brand = "samsung",
                samsungOneUiVersion = 40_100L,
            ),
        )
        assertFalse(
            DynamicColorSupport.isAvailable(
                sdkInt = 31,
                manufacturer = "Samsung",
                brand = "samsung",
                samsungOneUiVersion = 40_099L,
            ),
        )
        assertFalse(
            DynamicColorSupport.isAvailable(
                sdkInt = 32,
                manufacturer = "samsung",
                brand = "unknown",
                samsungOneUiVersion = -1L,
            ),
        )
    }
}
