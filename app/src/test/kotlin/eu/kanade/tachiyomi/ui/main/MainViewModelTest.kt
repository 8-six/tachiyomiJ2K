package eu.kanade.tachiyomi.ui.main

import android.content.Context
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class MainViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var preferences: Preferences
    private lateinit var availability: MutableStateFlow<Boolean?>
    private val badges = MutableStateFlow(MainBadges())

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)

        val context = RuntimeEnvironment.getApplication()
        val shared = context.getSharedPreferences("main-vm-${System.nanoTime()}", Context.MODE_PRIVATE)

        preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
        availability = MutableStateFlow(null)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads defaults on a fresh install`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()

            advanceUntilIdle()

            val state = viewModel.state.value

            assertEquals(0, state.startingTab)
            assertEquals(MainDestination.LIBRARY, state.startDestination)
            assertTrue(state.isBackToStart)
            assertEquals(PreferenceValues.NOVELS_TAB_AUTO, state.novelsTab)
            assertNull(state.isNovelAvailable)
            assertFalse(state.isNovelTabVisible)
            assertTrue(state.isBottomNavAutoHideEnabled)
            assertTrue(state.isBottomNavVisible)
            assertEquals(PreferenceValues.SideNavMode.DEFAULT, state.sideNavMode)
            assertEquals(1, state.sideNavIconAlignment)
            assertTrue(state.isSideNavExpanded)
            assertEquals(AppLanguage.SYSTEM, state.appLanguage)
            assertEquals(ThemeNightMode.FOLLOW_SYSTEM, state.theme.nightMode)
            assertFalse(state.theme.isAmoled)
            assertEquals(ThemeContrast.STANDARD, state.theme.contrast)
            assertEquals(ThemeCorners.ROUNDED, state.theme.corners)
            assertEquals(ThemeFont.SYSTEM, state.theme.font)
            assertEquals(ThemeDensity.COMFORTABLE, state.theme.density)
            assertFalse(state.theme.isReduceMotion)
            assertTrue(state.theme.lightTheme in Themes.entries)
            assertTrue(state.theme.darkTheme in Themes.darkThemeChoices)
        }

    @Test
    fun `loads stored navigation appearance and locale preferences`() =
        runTest(dispatcher) {
            preferences.startingTab().set(-3)
            preferences.backReturnsToStart().set(false)
            preferences.novelsTab().set(PreferenceValues.NOVELS_TAB_ALWAYS)
            preferences.hideBottomNavOnScroll().set(false)
            preferences.sideNavMode().set(PreferenceValues.SideNavMode.ALWAYS.prefValue)
            preferences.sideNavIconAlignment().set(2)
            preferences.sideNavExpanded().set(false)
            preferences.appLanguage().set(AppLanguage.PORTUGUESE_BRAZIL.tag)
            preferences.lightTheme().set(Themes.YOTSUBA.name)
            preferences.darkTheme().set(Themes.TOKYO_NIGHT.name)
            preferences.nightMode().set(2)
            preferences.themeDarkAmoled().set(true)
            preferences.colorContrast().set(2)
            preferences.cornerStyle().set(2)
            preferences.appFont().set(2)
            preferences.uiDensity().set(2)
            preferences.reduceMotion().set(true)

            val viewModel = createViewModel()

            advanceUntilIdle()

            val state = viewModel.state.value

            assertEquals(-3, state.startingTab)
            assertEquals(MainDestination.BROWSE, state.startDestination)
            assertFalse(state.isBackToStart)
            assertEquals(PreferenceValues.NOVELS_TAB_ALWAYS, state.novelsTab)
            assertTrue(state.isNovelTabVisible)
            assertFalse(state.isBottomNavAutoHideEnabled)
            assertEquals(PreferenceValues.SideNavMode.ALWAYS, state.sideNavMode)
            assertEquals(2, state.sideNavIconAlignment)
            assertFalse(state.isSideNavExpanded)
            assertEquals(AppLanguage.PORTUGUESE_BRAZIL, state.appLanguage)
            assertEquals(Themes.YOTSUBA, state.theme.lightTheme)
            assertEquals(Themes.TOKYO_NIGHT, state.theme.darkTheme)
            assertEquals(ThemeNightMode.DARK, state.theme.nightMode)
            assertTrue(state.theme.isAmoled)
            assertEquals(ThemeContrast.HIGH, state.theme.contrast)
            assertEquals(ThemeCorners.SQUARE, state.theme.corners)
            assertEquals(ThemeFont.SERIF, state.theme.font)
            assertEquals(ThemeDensity.COMPACT, state.theme.density)
            assertTrue(state.theme.isReduceMotion)
        }

    @Test
    fun `unsupported stored language and theme names fall back safely`() =
        runTest(dispatcher) {
            preferences.appLanguage().set("fr")
            preferences.lightTheme().set("NOT_A_THEME")
            preferences.darkTheme().set(Themes.YOTSUBA.name)
            preferences.nightMode().set(42)

            val viewModel = createViewModel()

            advanceUntilIdle()

            val state = viewModel.state.value

            assertEquals(AppLanguage.SYSTEM, state.appLanguage)
            assertTrue(state.theme.lightTheme in Themes.entries)
            assertTrue(state.theme.darkTheme in Themes.darkThemeChoices)
            assertEquals(Themes.MONET, state.theme.darkTheme)
            assertEquals(ThemeNightMode.FOLLOW_SYSTEM, state.theme.nightMode)
        }

    @Test
    fun `side navigation expansion events update state and persist the preference`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()

            advanceUntilIdle()

            viewModel.onEvent(MainEvent.SideNavExpandedChanged(false))
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isSideNavExpanded)
            assertFalse(preferences.sideNavExpanded().get())

            viewModel.onEvent(MainEvent.SideNavExpandedChanged(true))
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isSideNavExpanded)
            assertTrue(preferences.sideNavExpanded().get())
        }

    @Test
    fun `destination shown resets bottom nav visibility and updates the last used starting tab`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()

            advanceUntilIdle()
            viewModel.onEvent(MainEvent.BottomNavVisibilityChanged(false))

            viewModel.onEvent(MainEvent.DestinationShown(MainDestination.RECENTS_GROUPED))
            advanceUntilIdle()

            assertEquals(1, preferences.startingTab().get())
            assertEquals(1, viewModel.state.value.startingTab)
            assertTrue(viewModel.state.value.isBottomNavVisible)

            viewModel.onEvent(MainEvent.DestinationShown(MainDestination.BROWSE))
            viewModel.onEvent(MainEvent.DestinationShown(MainDestination.RECENTS_ALL))
            advanceUntilIdle()

            assertEquals(1, preferences.startingTab().get())

            viewModel.onEvent(MainEvent.DestinationShown(MainDestination.LIBRARY))
            advanceUntilIdle()

            assertEquals(0, preferences.startingTab().get())

            preferences.startingTab().set(-2)
            advanceUntilIdle()

            viewModel.onEvent(MainEvent.DestinationShown(MainDestination.RECENTS_GROUPED))
            advanceUntilIdle()

            assertEquals(-2, preferences.startingTab().get())
            assertEquals(-2, viewModel.state.value.startingTab)

            viewModel.onEvent(MainEvent.DestinationShown(null))

            assertEquals(-2, preferences.startingTab().get())
        }

    @Test
    fun `novel availability and tab mode events drive visibility from three availability states`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()

            advanceUntilIdle()

            assertNull(viewModel.state.value.isNovelAvailable)
            assertFalse(viewModel.state.value.isNovelTabVisible)

            availability.value = true
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isNovelAvailable == true)
            assertTrue(viewModel.state.value.isNovelTabVisible)

            availability.value = false
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isNovelAvailable == true)
            assertFalse(viewModel.state.value.isNovelTabVisible)

            preferences.novelsTab().set(PreferenceValues.NOVELS_TAB_ALWAYS)
            advanceUntilIdle()

            assertEquals(PreferenceValues.NOVELS_TAB_ALWAYS, viewModel.state.value.novelsTab)
            assertTrue(viewModel.state.value.isNovelTabVisible)

            viewModel.onEvent(MainEvent.NovelsTabChanged(PreferenceValues.NOVELS_TAB_AUTO))
            availability.value = null
            advanceUntilIdle()

            assertNull(viewModel.state.value.isNovelAvailable)
            assertFalse(viewModel.state.value.isNovelTabVisible)

            viewModel.onEvent(MainEvent.NovelsTabChanged(PreferenceValues.NOVELS_TAB_NEVER))
            availability.value = true
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isNovelTabVisible)
        }

    @Test
    fun `preference changes update navigation and theme state while the screen stays open`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()

            advanceUntilIdle()
            preferences.startingTab().set(-1)
            preferences.backReturnsToStart().set(false)
            preferences.novelsTab().set(PreferenceValues.NOVELS_TAB_AUTO)
            preferences.hideBottomNavOnScroll().set(false)
            preferences.sideNavMode().set(PreferenceValues.SideNavMode.NEVER.prefValue)
            preferences.sideNavIconAlignment().set(0)
            preferences.sideNavExpanded().set(false)
            preferences.appLanguage().set(AppLanguage.ENGLISH.tag)
            preferences.lightTheme().set(Themes.LAVENDER.name)
            preferences.darkTheme().set(Themes.TOKYO_NIGHT.name)
            preferences.nightMode().set(1)
            preferences.themeDarkAmoled().set(true)
            preferences.colorContrast().set(1)
            preferences.cornerStyle().set(1)
            preferences.appFont().set(1)
            preferences.uiDensity().set(1)
            preferences.reduceMotion().set(true)
            advanceUntilIdle()

            val state = viewModel.state.value

            assertEquals(-1, state.startingTab)
            assertFalse(state.isBackToStart)
            assertEquals(PreferenceValues.NOVELS_TAB_AUTO, state.novelsTab)
            assertFalse(state.isBottomNavAutoHideEnabled)
            assertEquals(PreferenceValues.SideNavMode.NEVER, state.sideNavMode)
            assertEquals(0, state.sideNavIconAlignment)
            assertFalse(state.isSideNavExpanded)
            assertEquals(AppLanguage.ENGLISH, state.appLanguage)
            assertEquals(Themes.LAVENDER, state.theme.lightTheme)
            assertEquals(Themes.TOKYO_NIGHT, state.theme.darkTheme)
            assertEquals(ThemeNightMode.LIGHT, state.theme.nightMode)
            assertTrue(state.theme.isAmoled)
            assertEquals(ThemeContrast.MEDIUM, state.theme.contrast)
            assertEquals(ThemeCorners.MORE_ROUNDED, state.theme.corners)
            assertEquals(ThemeFont.ROUNDED, state.theme.font)
            assertEquals(ThemeDensity.COMFORTABLE, state.theme.density)
            assertTrue(state.theme.isReduceMotion)

            preferences.nightMode().set(-1)
            advanceUntilIdle()

            assertEquals(ThemeNightMode.FOLLOW_SYSTEM, viewModel.state.value.theme.nightMode)
        }

    @Test
    fun `keeps the recents view picked last with the j2k values`() =
        runTest(dispatcher) {
            preferences.recentsViewType().set(2)

            val viewModel = createViewModel()

            assertEquals(MainDestination.HISTORY, viewModel.state.value.recentsView)

            viewModel.onEvent(MainEvent.RecentsViewPicked(MainDestination.UPDATES))

            assertEquals(MainDestination.UPDATES, viewModel.state.value.recentsView)
            assertEquals(3, preferences.recentsViewType().get())

            viewModel.onEvent(MainEvent.RecentsViewPicked(MainDestination.UPCOMING))

            assertEquals(MainDestination.UPDATES, viewModel.state.value.recentsView)
            assertEquals(3, preferences.recentsViewType().get())
        }

    @Test
    fun `follows incognito mode`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()

            preferences.incognitoMode().set(true)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isIncognito)
        }

    @Test
    fun `follows the marks of the navigation items`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()

            badges.value = MainBadges(extensionUpdates = 3, hasDownloadQueue = true)
            advanceUntilIdle()

            assertEquals(badges.value, viewModel.state.value.badges)
        }

    private fun createViewModel(): MainViewModel =
        MainViewModel(
            preferences = preferences,
            navigationBadges = { badges },
            novelAvailability =
                object : NovelAvailability {
                    override val available: Flow<Boolean?> = availability
                },
        )
}
