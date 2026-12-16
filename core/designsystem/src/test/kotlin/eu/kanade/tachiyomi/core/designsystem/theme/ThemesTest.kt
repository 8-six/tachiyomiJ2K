package eu.kanade.tachiyomi.core.designsystem.theme

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ThemesTest {
    @Test
    fun `the enum has the eleven J2K themes in order`() {
        val names = Themes.entries.map { it.name }

        assertEquals(
            listOf(
                "MONET",
                "DEFAULT",
                "SPRING_AND_DUSK",
                "STRAWBERRIES",
                "TEAL_AND_SAPPHIRE",
                "LAVENDER",
                "TOKYO_NIGHT",
                "TAKO",
                "YIN_AND_YANG",
                "LIME",
                "YOTSUBA",
            ),
            names,
        )
    }

    @Test
    fun `stored names map back to the same theme`() {
        Themes.entries.forEach { theme ->
            assertEquals(theme, Themes.fromStorage(theme.name))
        }
    }

    @Test
    fun `unknown or missing stored names fall back to the dynamic default`() {
        assertNull(Themes.fromStorage(null))
        assertNull(Themes.fromStorage("NOT_A_THEME"))
        assertEquals(Themes.MONET, Themes.resolve(stored = null, dynamicColorSupported = true))
        assertEquals(Themes.MONET, Themes.resolve(stored = "NOT_A_THEME", dynamicColorSupported = true))
        assertEquals(Themes.DEFAULT, Themes.resolve(stored = null, dynamicColorSupported = false))
        assertEquals(Themes.DEFAULT, Themes.resolve(stored = "NOT_A_THEME", dynamicColorSupported = false))
    }

    @Test
    fun `an explicit stored theme wins over the dynamic default`() {
        assertEquals(Themes.LAVENDER, Themes.resolve(stored = "LAVENDER", dynamicColorSupported = true))
        assertEquals(Themes.YOTSUBA, Themes.resolve(stored = "YOTSUBA", dynamicColorSupported = false))
    }

    @Test
    fun `all themes follow the system except Yotsuba`() {
        Themes.entries.forEach { theme ->
            assertEquals(theme != Themes.YOTSUBA, theme.isFollowingSystem)
        }
    }

    @Test
    fun `dark theme choices exclude themes that do not follow the system`() {
        assertFalse(Themes.YOTSUBA in Themes.darkThemeChoices)
        assertEquals(Themes.entries.size - 1, Themes.darkThemeChoices.size)
    }

    @Test
    fun `resolveDark rejects a light-only stored or fallback theme`() {
        assertEquals(Themes.TOKYO_NIGHT, Themes.resolveDark(stored = "TOKYO_NIGHT", fallback = "YOTSUBA"))
        assertEquals(Themes.DEFAULT, Themes.resolveDark(stored = "YOTSUBA", fallback = "DEFAULT"))
        assertEquals(Themes.MONET, Themes.resolveDark(stored = "YOTSUBA", fallback = "YOTSUBA"))
        assertEquals(Themes.LAVENDER, Themes.resolveDark(stored = "NOT_A_THEME", fallback = "LAVENDER"))
    }

    @Test
    fun `themes without a dark name reuse their light name`() {
        assertEquals(Themes.TAKO.nameRes, Themes.TAKO.darkNameRes)
        assertEquals(Themes.YOTSUBA.nameRes, Themes.YOTSUBA.darkNameRes)
        assertEquals(Themes.MONET.altNameRes, Themes.MONET.darkNameRes)
        Themes.entries.forEach { theme ->
            assertTrue(theme.nameRes != 0)
            assertTrue(theme.darkNameRes != 0)
        }

        assertFalse(Themes.MONET.nameRes == Themes.MONET.darkNameRes)
    }

    @Test
    fun `appearance levels map from the J2K integer order`() {
        assertEquals(ThemeContrast.STANDARD, ThemeContrast.fromLevel(0))
        assertEquals(ThemeContrast.HIGH, ThemeContrast.fromLevel(2))
        assertEquals(ThemeContrast.STANDARD, ThemeContrast.fromLevel(99))
        assertEquals(ThemeCorners.ROUNDED, ThemeCorners.fromLevel(0))
        assertEquals(ThemeCorners.SQUARE, ThemeCorners.fromLevel(2))
        assertEquals(ThemeCorners.ROUNDED, ThemeCorners.fromLevel(-1))
        assertEquals(ThemeFont.SYSTEM, ThemeFont.fromLevel(0))
        assertEquals(ThemeFont.SERIF, ThemeFont.fromLevel(2))
        assertEquals(ThemeFont.SYSTEM, ThemeFont.fromLevel(4))
        assertEquals(ThemeDensity.SPACIOUS, ThemeDensity.fromLevel(0))
        assertEquals(ThemeDensity.COMPACT, ThemeDensity.fromLevel(2))
        assertEquals(ThemeDensity.SPACIOUS, ThemeDensity.fromLevel(4))
    }

    @Test
    fun `night mode resolves system light and dark`() {
        assertFalse(ThemeNightMode.FOLLOW_SYSTEM.isDark(systemDark = false))
        assertTrue(ThemeNightMode.FOLLOW_SYSTEM.isDark(systemDark = true))
        assertFalse(ThemeNightMode.LIGHT.isDark(systemDark = true))
        assertTrue(ThemeNightMode.DARK.isDark(systemDark = false))
    }
}
