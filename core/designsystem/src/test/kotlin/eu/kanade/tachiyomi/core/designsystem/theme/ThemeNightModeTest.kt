package eu.kanade.tachiyomi.core.designsystem.theme

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ThemeNightModeTest {
    @Test
    fun `stored J2K night mode values map to the theme enum`() {
        assertEquals(ThemeNightMode.FOLLOW_SYSTEM, ThemeNightMode.fromStored(-1))
        assertEquals(ThemeNightMode.LIGHT, ThemeNightMode.fromStored(1))
        assertEquals(ThemeNightMode.DARK, ThemeNightMode.fromStored(2))
        assertEquals(ThemeNightMode.FOLLOW_SYSTEM, ThemeNightMode.fromStored(0))
        assertEquals(ThemeNightMode.FOLLOW_SYSTEM, ThemeNightMode.fromStored(99))
    }

    @Test
    fun `toStored uses the J2K integer mapping`() {
        assertEquals(-1, ThemeNightMode.toStored(ThemeNightMode.FOLLOW_SYSTEM))
        assertEquals(1, ThemeNightMode.toStored(ThemeNightMode.LIGHT))
        assertEquals(2, ThemeNightMode.toStored(ThemeNightMode.DARK))
    }

    @Test
    fun `darkness follows the mode and not the system in explicit modes`() {
        assertFalse(ThemeNightMode.FOLLOW_SYSTEM.isDark(systemDark = false))
        assertTrue(ThemeNightMode.FOLLOW_SYSTEM.isDark(systemDark = true))
        assertFalse(ThemeNightMode.LIGHT.isDark(systemDark = true))
        assertTrue(ThemeNightMode.DARK.isDark(systemDark = false))
    }
}
