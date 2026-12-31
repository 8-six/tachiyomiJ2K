package eu.kanade.tachiyomi.ui.main

import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.ui.navigation.BrowseRoute
import eu.kanade.tachiyomi.ui.navigation.EntryRoute
import eu.kanade.tachiyomi.ui.navigation.ExtensionsRoute
import eu.kanade.tachiyomi.ui.navigation.LibraryRoute
import eu.kanade.tachiyomi.ui.navigation.MangaReaderRoute
import eu.kanade.tachiyomi.ui.navigation.MigrationRoute
import eu.kanade.tachiyomi.ui.navigation.NovelReaderRoute
import eu.kanade.tachiyomi.ui.navigation.RecentsRoute
import eu.kanade.tachiyomi.ui.navigation.SettingsRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MainNavigationTest {
    @Test
    fun `starting tab values map to the J2K destinations`() {
        assertEquals(MainDestination.LIBRARY, startDestinationFor(0))
        assertEquals(MainDestination.LIBRARY, startDestinationFor(-1))
        assertEquals(MainDestination.RECENTS, startDestinationFor(1))
        assertEquals(MainDestination.RECENTS, startDestinationFor(-2))
        assertEquals(MainDestination.BROWSE, startDestinationFor(-3))
        assertEquals(MainDestination.LIBRARY, startDestinationFor(99))
    }

    @Test
    fun `main destinations round trip through routes`() {
        val destinations = MainDestination.entries
        val expectedRoutes =
            mapOf(
                MainDestination.LIBRARY to LibraryRoute,
                MainDestination.RECENTS to RecentsRoute,
                MainDestination.BROWSE to BrowseRoute,
                MainDestination.EXTENSIONS to ExtensionsRoute,
                MainDestination.SETTINGS to SettingsRoute(),
            )

        destinations.forEach { destination ->
            val route = routeFor(destination)

            assertEquals(expectedRoutes.getValue(destination), route)
            assertEquals(destination, destinationOf(route))
        }
    }

    @Test
    fun `non root routes have no shell destination`() {
        assertNull(destinationOf(null))
        assertNull(destinationOf(EntryRoute(sourceId = 1L, path = "/a")))
        assertNull(destinationOf(MigrationRoute(sourceId = 1L, path = "/a")))
        assertNull(destinationOf(MangaReaderRoute(sourceId = 1L, path = "/a", chapterPath = "/c")))
        assertNull(destinationOf(NovelReaderRoute(sourceId = 1L, path = "/a", chapterPath = "/c")))
    }

    @Test
    fun `side navigation follows the mode and the 720dp default breakpoint`() {
        assertFalse(shouldUseSideNavigation(719f, PreferenceValues.SideNavMode.DEFAULT))
        assertTrue(shouldUseSideNavigation(720f, PreferenceValues.SideNavMode.DEFAULT))
        assertFalse(shouldUseSideNavigation(1000f, PreferenceValues.SideNavMode.NEVER))
        assertTrue(shouldUseSideNavigation(300f, PreferenceValues.SideNavMode.ALWAYS))
    }

    @Test
    fun `back returns to the starting destination only when enabled and away from it`() {
        val state =
            MainUiState(
                startingTab = -2,
                isBackToStart = true,
            )

        assertEquals(MainBackDecision.GoTo(MainDestination.RECENTS), state.backDecision(MainDestination.BROWSE))
        assertEquals(MainBackDecision.Exit, state.backDecision(MainDestination.RECENTS))
        assertEquals(MainBackDecision.Exit, state.copy(isBackToStart = false).backDecision(MainDestination.BROWSE))

        val libraryStart = state.copy(startingTab = -1)

        assertEquals(MainBackDecision.GoTo(MainDestination.LIBRARY), libraryStart.backDecision(MainDestination.BROWSE))
        assertEquals(MainBackDecision.Exit, libraryStart.backDecision(MainDestination.LIBRARY))
    }

    @Test
    fun `destination shown resets bottom nav visibility`() {
        val hidden = MainUiState(isBottomNavVisible = false)

        val shown = hidden.reduce(MainEvent.DestinationShown(MainDestination.RECENTS))

        assertTrue(shown.isBottomNavVisible)
        assertEquals(hidden.copy(isBottomNavVisible = true), shown)
        assertTrue(hidden.reduce(MainEvent.DestinationShown(null)).isBottomNavVisible)
    }

    @Test
    fun `bottom nav visibility can only hide when the preference is enabled`() {
        val visible = MainUiState(isBottomNavAutoHideEnabled = true)

        assertFalse(visible.reduce(MainEvent.BottomNavVisibilityChanged(false)).isBottomNavVisible)
        assertTrue(
            visible
                .copy(isBottomNavVisible = false)
                .reduce(MainEvent.BottomNavVisibilityChanged(true))
                .isBottomNavVisible,
        )

        val disabled =
            MainUiState(isBottomNavAutoHideEnabled = true, isBottomNavVisible = false)
                .reduce(MainEvent.HideBottomNavOnScrollChanged(false))

        assertFalse(disabled.isBottomNavAutoHideEnabled)
        assertTrue(disabled.isBottomNavVisible)
        assertTrue(disabled.reduce(MainEvent.BottomNavVisibilityChanged(false)).isBottomNavVisible)
    }

    @Test
    fun `navigation and appearance preference events update the state`() {
        val state =
            MainUiState().copy(
                appLanguage = AppLanguage.SYSTEM,
                theme = MainThemeState(),
            )

        assertEquals(-2, state.reduce(MainEvent.StartingTabChanged(-2)).startingTab)
        assertFalse(state.reduce(MainEvent.BackToStartChanged(false)).isBackToStart)
        assertFalse(state.reduce(MainEvent.HideBottomNavOnScrollChanged(false)).isBottomNavAutoHideEnabled)
        assertEquals(
            PreferenceValues.SideNavMode.ALWAYS,
            state.reduce(MainEvent.SideNavModeChanged(PreferenceValues.SideNavMode.ALWAYS)).sideNavMode,
        )
        assertEquals(0, state.reduce(MainEvent.SideNavIconAlignmentChanged(0)).sideNavIconAlignment)
        assertFalse(state.reduce(MainEvent.SideNavExpandedChanged(false)).isSideNavExpanded)
        assertEquals(AppLanguage.ENGLISH, state.reduce(MainEvent.AppLanguageChanged(AppLanguage.ENGLISH)).appLanguage)

        val theme =
            MainThemeState(
                lightTheme = Themes.YOTSUBA,
                darkTheme = Themes.TOKYO_NIGHT,
                nightMode = ThemeNightMode.LIGHT,
                isAmoled = true,
                contrast = ThemeContrast.HIGH,
                corners = ThemeCorners.SQUARE,
                font = ThemeFont.SERIF,
                density = ThemeDensity.COMPACT,
                isReduceMotion = true,
            )
        val changed = state.reduce(MainEvent.ThemeChanged(theme))

        assertEquals(theme, changed.theme)
    }

    @Test
    fun `active theme follows night mode`() {
        val theme =
            MainThemeState(
                lightTheme = Themes.DEFAULT,
                darkTheme = Themes.TOKYO_NIGHT,
                nightMode = ThemeNightMode.FOLLOW_SYSTEM,
            )

        assertEquals(Themes.DEFAULT, theme.activeTheme(systemDark = false))
        assertEquals(Themes.TOKYO_NIGHT, theme.activeTheme(systemDark = true))
        assertEquals(Themes.DEFAULT, theme.copy(nightMode = ThemeNightMode.LIGHT).activeTheme(systemDark = true))
        assertEquals(Themes.TOKYO_NIGHT, theme.copy(nightMode = ThemeNightMode.DARK).activeTheme(systemDark = false))

        val yotsuba = theme.copy(lightTheme = Themes.YOTSUBA, darkTheme = Themes.YOTSUBA)

        assertEquals(Themes.YOTSUBA, yotsuba.activeTheme(systemDark = true))
        assertFalse(Themes.YOTSUBA.isFollowingSystem)
    }
}
