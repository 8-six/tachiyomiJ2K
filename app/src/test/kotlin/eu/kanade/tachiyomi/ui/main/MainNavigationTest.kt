package eu.kanade.tachiyomi.ui.main

import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.ui.navigation.BrowseRoute
import eu.kanade.tachiyomi.ui.navigation.EntryRoute
import eu.kanade.tachiyomi.ui.navigation.ExtensionsRoute
import eu.kanade.tachiyomi.ui.navigation.HistoryRoute
import eu.kanade.tachiyomi.ui.navigation.LibraryRoute
import eu.kanade.tachiyomi.ui.navigation.MangaReaderRoute
import eu.kanade.tachiyomi.ui.navigation.MigrationRoute
import eu.kanade.tachiyomi.ui.navigation.NovelReaderRoute
import eu.kanade.tachiyomi.ui.navigation.RecentsMode
import eu.kanade.tachiyomi.ui.navigation.RecentsRoute
import eu.kanade.tachiyomi.ui.navigation.SettingsRoute
import eu.kanade.tachiyomi.ui.navigation.UpcomingRoute
import eu.kanade.tachiyomi.ui.navigation.UpdatesRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MainNavigationTest {
    @Test
    fun `only the updates action opens a tab from an intent`() {
        assertEquals(MainDestination.UPDATES, destinationForAction(ACTION_OPEN_UPDATES))
        assertNull(destinationForAction("android.intent.action.MAIN"))
        assertNull(destinationForAction(null))
    }

    @Test
    fun `starting tab values map to the J2K destinations`() {
        assertEquals(MainDestination.LIBRARY, startDestinationFor(0))
        assertEquals(MainDestination.LIBRARY, startDestinationFor(-1))
        assertEquals(MainDestination.RECENTS_GROUPED, startDestinationFor(1))
        assertEquals(MainDestination.RECENTS_GROUPED, startDestinationFor(-2))
        assertEquals(MainDestination.BROWSE, startDestinationFor(-3))
        assertEquals(MainDestination.LIBRARY, startDestinationFor(99))
    }

    @Test
    fun `main destinations round trip through routes`() {
        val destinations = MainDestination.entries
        val expectedRoutes =
            mapOf(
                MainDestination.LIBRARY to LibraryRoute(kind = MediaKind.MANGA),
                MainDestination.NOVELS to LibraryRoute(kind = MediaKind.NOVEL),
                MainDestination.RECENTS_GROUPED to RecentsRoute(mode = RecentsMode.GROUPED),
                MainDestination.RECENTS_ALL to RecentsRoute(mode = RecentsMode.ALL),
                MainDestination.HISTORY to HistoryRoute,
                MainDestination.UPDATES to UpdatesRoute,
                MainDestination.UPCOMING to UpcomingRoute,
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
    fun `novel tab visibility follows automatic always and never`() {
        assertFalse(novelsTabVisible(PreferenceValues.NOVELS_TAB_AUTO, availability = null))
        assertFalse(novelsTabVisible(PreferenceValues.NOVELS_TAB_AUTO, availability = false))
        assertTrue(novelsTabVisible(PreferenceValues.NOVELS_TAB_AUTO, availability = true))
        assertTrue(novelsTabVisible(PreferenceValues.NOVELS_TAB_ALWAYS, availability = null))
        assertTrue(novelsTabVisible(PreferenceValues.NOVELS_TAB_ALWAYS, availability = false))
        assertFalse(novelsTabVisible(PreferenceValues.NOVELS_TAB_NEVER, availability = null))
        assertFalse(novelsTabVisible(PreferenceValues.NOVELS_TAB_NEVER, availability = true))
    }

    @Test
    fun `novel tab is definitively hidden only for never or automatic without novels`() {
        assertFalse(novelsTabDefinitivelyHidden(PreferenceValues.NOVELS_TAB_AUTO, availability = null))
        assertTrue(novelsTabDefinitivelyHidden(PreferenceValues.NOVELS_TAB_AUTO, availability = false))
        assertFalse(novelsTabDefinitivelyHidden(PreferenceValues.NOVELS_TAB_AUTO, availability = true))
        assertFalse(novelsTabDefinitivelyHidden(PreferenceValues.NOVELS_TAB_ALWAYS, availability = null))
        assertFalse(novelsTabDefinitivelyHidden(PreferenceValues.NOVELS_TAB_ALWAYS, availability = false))
        assertTrue(novelsTabDefinitivelyHidden(PreferenceValues.NOVELS_TAB_NEVER, availability = null))
        assertTrue(novelsTabDefinitivelyHidden(PreferenceValues.NOVELS_TAB_NEVER, availability = true))
    }

    @Test
    fun `main ui state derives novel visibility from mode and availability`() {
        assertFalse(MainUiState().isNovelTabVisible)
        assertFalse(MainUiState(isNovelAvailable = false).isNovelTabVisible)
        assertTrue(MainUiState(isNovelAvailable = true).isNovelTabVisible)
        assertTrue(MainUiState(novelsTab = PreferenceValues.NOVELS_TAB_ALWAYS).isNovelTabVisible)
        assertFalse(
            MainUiState(
                novelsTab = PreferenceValues.NOVELS_TAB_NEVER,
                isNovelAvailable = true,
            ).isNovelTabVisible,
        )
    }

    @Test
    fun `back leaves a recents view opened over the picked one for the picked one`() {
        val state = MainUiState(startingTab = -2, isBackToStart = false, recentsView = MainDestination.HISTORY)

        assertEquals(MainBackDecision.GoTo(MainDestination.HISTORY), state.backDecision(MainDestination.UPDATES))
        assertEquals(MainBackDecision.GoTo(MainDestination.HISTORY), state.backDecision(MainDestination.UPCOMING))
        assertEquals(MainBackDecision.Exit, state.backDecision(MainDestination.HISTORY))
        assertEquals(MainDestination.HISTORY, state.startDestination)
    }

    @Test
    fun `back returns to the starting destination only when enabled and away from it`() {
        val state =
            MainUiState(
                startingTab = -2,
                isBackToStart = true,
            )

        assertEquals(MainBackDecision.GoTo(MainDestination.RECENTS_GROUPED), state.backDecision(MainDestination.BROWSE))
        assertEquals(MainBackDecision.Exit, state.backDecision(MainDestination.RECENTS_GROUPED))
        assertEquals(MainBackDecision.Exit, state.copy(isBackToStart = false).backDecision(MainDestination.BROWSE))

        val libraryStart = state.copy(startingTab = -1)

        assertEquals(MainBackDecision.GoTo(MainDestination.LIBRARY), libraryStart.backDecision(MainDestination.NOVELS))
        assertEquals(MainBackDecision.Exit, libraryStart.backDecision(MainDestination.LIBRARY))
    }

    @Test
    fun `destination shown resets bottom nav visibility`() {
        val hidden = MainUiState(isBottomNavVisible = false)

        val shown = hidden.reduce(MainEvent.DestinationShown(MainDestination.RECENTS_ALL))

        assertTrue(shown.isBottomNavVisible)
        assertEquals(hidden.copy(isBottomNavVisible = true), shown)
        assertTrue(hidden.reduce(MainEvent.DestinationShown(null)).isBottomNavVisible)
    }

    @Test
    fun `novel availability and tab mode events update the tri-state state`() {
        val unknown = MainUiState(novelsTab = PreferenceValues.NOVELS_TAB_AUTO)

        assertNull(unknown.isNovelAvailable)
        assertFalse(unknown.isNovelTabVisible)

        val available = unknown.reduce(MainEvent.NovelAvailabilityChanged(true))

        assertTrue(available.isNovelAvailable == true)
        assertTrue(available.isNovelTabVisible)

        val unavailable = available.reduce(MainEvent.NovelAvailabilityChanged(false))

        assertFalse(unavailable.isNovelAvailable == true)
        assertFalse(unavailable.isNovelTabVisible)

        val always = unknown.reduce(MainEvent.NovelsTabChanged(PreferenceValues.NOVELS_TAB_ALWAYS))

        assertTrue(always.isNovelTabVisible)

        val never = always.reduce(MainEvent.NovelsTabChanged(PreferenceValues.NOVELS_TAB_NEVER))

        assertFalse(never.isNovelTabVisible)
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
        assertEquals(PreferenceValues.NOVELS_TAB_NEVER, state.reduce(MainEvent.NovelsTabChanged(2)).novelsTab)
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
