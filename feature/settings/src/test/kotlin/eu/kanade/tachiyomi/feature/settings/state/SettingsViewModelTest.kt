package eu.kanade.tachiyomi.feature.settings.state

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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SettingsViewModelTest {
    private lateinit var preferences: Preferences

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        val shared = context.getSharedPreferences("settings-vm-${System.nanoTime()}", Context.MODE_PRIVATE)

        preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
    }

    @Test
    fun `loads defaults on a fresh install`() {
        val state = SettingsViewModel(preferences, ShizukuInstallCheck { true }).state.value

        assertEquals(0, state.startingTab)
        assertTrue(state.isBackToStart)
        assertEquals(AppLanguage.SYSTEM, state.appLanguage)
        assertEquals(PreferenceValues.NOVELS_TAB_AUTO, state.novelsTab)
        assertTrue(state.isBottomNavAutoHideEnabled)
        assertEquals(PreferenceValues.SideNavMode.DEFAULT, state.sideNavMode)
        assertEquals(1, state.sideNavIconAlignment)
        assertTrue(state.isSideNavExpanded)
        assertTrue(state.lightTheme in Themes.entries)
        assertTrue(state.darkTheme in Themes.darkThemeChoices)
        assertEquals(ThemeNightMode.FOLLOW_SYSTEM, state.nightMode)
        assertFalse(state.isAmoled)
        assertEquals(ThemeContrast.STANDARD, state.contrast)
        assertEquals(ThemeCorners.ROUNDED, state.corners)
        assertEquals(ThemeFont.SYSTEM, state.font)
        assertEquals(ThemeDensity.SPACIOUS, state.density)
        assertFalse(state.isReduceMotion)
    }

    @Test
    fun `loads stored preferences and maps stored enum integers`() {
        preferences.startingTab().set(-2)
        preferences.backReturnsToStart().set(false)
        preferences.appLanguage().set(AppLanguage.ENGLISH.tag)
        preferences.novelsTab().set(PreferenceValues.NOVELS_TAB_NEVER)
        preferences.hideBottomNavOnScroll().set(false)
        preferences.sideNavMode().set(PreferenceValues.SideNavMode.ALWAYS.prefValue)
        preferences.sideNavIconAlignment().set(0)
        preferences.sideNavExpanded().set(false)
        preferences.lightTheme().set(Themes.LIME.name)
        preferences.darkTheme().set(Themes.TOKYO_NIGHT.name)
        preferences.nightMode().set(2)
        preferences.themeDarkAmoled().set(true)
        preferences.colorContrast().set(2)
        preferences.cornerStyle().set(2)
        preferences.appFont().set(2)
        preferences.uiDensity().set(2)
        preferences.reduceMotion().set(true)

        val state = SettingsViewModel(preferences, ShizukuInstallCheck { true }).state.value

        assertEquals(-2, state.startingTab)
        assertFalse(state.isBackToStart)
        assertEquals(AppLanguage.ENGLISH, state.appLanguage)
        assertEquals(PreferenceValues.NOVELS_TAB_NEVER, state.novelsTab)
        assertFalse(state.isBottomNavAutoHideEnabled)
        assertEquals(PreferenceValues.SideNavMode.ALWAYS, state.sideNavMode)
        assertEquals(0, state.sideNavIconAlignment)
        assertFalse(state.isSideNavExpanded)
        assertEquals(Themes.LIME, state.lightTheme)
        assertEquals(Themes.TOKYO_NIGHT, state.darkTheme)
        assertEquals(ThemeNightMode.DARK, state.nightMode)
        assertTrue(state.isAmoled)
        assertEquals(ThemeContrast.HIGH, state.contrast)
        assertEquals(ThemeCorners.SQUARE, state.corners)
        assertEquals(ThemeFont.SERIF, state.font)
        assertEquals(ThemeDensity.COMPACT, state.density)
        assertTrue(state.isReduceMotion)
    }

    @Test
    fun `ineligible stored dark themes normalize to an eligible theme`() {
        preferences.darkTheme().set(Themes.YOTSUBA.name)

        val state = SettingsViewModel(preferences, ShizukuInstallCheck { true }).state.value

        assertFalse(state.darkTheme == Themes.YOTSUBA)
        assertTrue(state.darkTheme in Themes.darkThemeChoices)
        assertEquals(Themes.MONET, state.darkTheme)
    }

    @Test
    fun `unsupported stored values fall back safely`() {
        preferences.appLanguage().set("fr")
        preferences.nightMode().set(42)
        preferences.sideNavMode().set(99)
        preferences.lightTheme().set("NOT_A_THEME")
        preferences.darkTheme().set(Themes.YOTSUBA.name)

        val state = SettingsViewModel(preferences, ShizukuInstallCheck { true }).state.value

        assertEquals(AppLanguage.SYSTEM, state.appLanguage)
        assertEquals(ThemeNightMode.FOLLOW_SYSTEM, state.nightMode)
        assertEquals(PreferenceValues.SideNavMode.DEFAULT, state.sideNavMode)
        assertTrue(state.lightTheme in Themes.entries)
        assertTrue(state.darkTheme in Themes.darkThemeChoices)
    }

    @Test
    fun `general events update state and persist preferences`() {
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        viewModel.onEvent(SettingsEvent.StartingTabChanged(-3))
        assertEquals(-3, viewModel.state.value.startingTab)
        assertEquals(-3, preferences.startingTab().get())

        viewModel.onEvent(SettingsEvent.BackToStartChanged(false))
        assertFalse(viewModel.state.value.isBackToStart)
        assertFalse(preferences.backReturnsToStart().get())

        viewModel.onEvent(SettingsEvent.AppLanguageChanged(AppLanguage.PORTUGUESE_BRAZIL))
        assertEquals(AppLanguage.PORTUGUESE_BRAZIL, viewModel.state.value.appLanguage)
        assertEquals("pt-BR", preferences.appLanguage().get())

        viewModel.onEvent(SettingsEvent.AppLanguageChanged(AppLanguage.SYSTEM))
        assertEquals(AppLanguage.SYSTEM, viewModel.state.value.appLanguage)
        assertEquals("", preferences.appLanguage().get())
    }

    @Test
    fun `appearance events update state and persist preferences`() {
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        viewModel.onEvent(SettingsEvent.LightThemeChanged(Themes.LIME))
        assertEquals(Themes.LIME, viewModel.state.value.lightTheme)
        assertEquals(Themes.LIME.name, preferences.lightTheme().get())

        viewModel.onEvent(SettingsEvent.DarkThemeChanged(Themes.TOKYO_NIGHT))
        assertEquals(Themes.TOKYO_NIGHT, viewModel.state.value.darkTheme)
        assertEquals(Themes.TOKYO_NIGHT.name, preferences.darkTheme().get())

        viewModel.onEvent(SettingsEvent.NightModeChanged(ThemeNightMode.DARK))
        assertEquals(ThemeNightMode.DARK, viewModel.state.value.nightMode)
        assertEquals(2, preferences.nightMode().get())

        viewModel.onEvent(SettingsEvent.NightModeChanged(ThemeNightMode.LIGHT))
        assertEquals(1, preferences.nightMode().get())

        viewModel.onEvent(SettingsEvent.NightModeChanged(ThemeNightMode.FOLLOW_SYSTEM))
        assertEquals(-1, preferences.nightMode().get())

        viewModel.onEvent(SettingsEvent.AmoledChanged(true))
        assertTrue(viewModel.state.value.isAmoled)
        assertTrue(preferences.themeDarkAmoled().get())

        viewModel.onEvent(SettingsEvent.ContrastChanged(ThemeContrast.HIGH))
        assertEquals(ThemeContrast.HIGH, viewModel.state.value.contrast)
        assertEquals(2, preferences.colorContrast().get())

        viewModel.onEvent(SettingsEvent.CornersChanged(ThemeCorners.SQUARE))
        assertEquals(ThemeCorners.SQUARE, viewModel.state.value.corners)
        assertEquals(2, preferences.cornerStyle().get())

        viewModel.onEvent(SettingsEvent.FontChanged(ThemeFont.SERIF))
        assertEquals(ThemeFont.SERIF, viewModel.state.value.font)
        assertEquals(2, preferences.appFont().get())

        viewModel.onEvent(SettingsEvent.DensityChanged(ThemeDensity.COMPACT))
        assertEquals(ThemeDensity.COMPACT, viewModel.state.value.density)
        assertEquals(2, preferences.uiDensity().get())

        viewModel.onEvent(SettingsEvent.ReduceMotionChanged(true))
        assertTrue(viewModel.state.value.isReduceMotion)
        assertTrue(preferences.reduceMotion().get())
    }

    @Test
    fun `navigation events update state and persist preferences`() {
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        viewModel.onEvent(SettingsEvent.NovelsTabChanged(PreferenceValues.NOVELS_TAB_NEVER))
        assertEquals(PreferenceValues.NOVELS_TAB_NEVER, viewModel.state.value.novelsTab)
        assertEquals(PreferenceValues.NOVELS_TAB_NEVER, preferences.novelsTab().get())

        viewModel.onEvent(SettingsEvent.HideBottomNavOnScrollChanged(false))
        assertFalse(viewModel.state.value.isBottomNavAutoHideEnabled)
        assertFalse(preferences.hideBottomNavOnScroll().get())

        viewModel.onEvent(SettingsEvent.SideNavModeChanged(PreferenceValues.SideNavMode.ALWAYS))
        assertEquals(PreferenceValues.SideNavMode.ALWAYS, viewModel.state.value.sideNavMode)
        assertEquals(PreferenceValues.SideNavMode.ALWAYS.prefValue, preferences.sideNavMode().get())

        viewModel.onEvent(SettingsEvent.SideNavIconAlignmentChanged(2))
        assertEquals(2, viewModel.state.value.sideNavIconAlignment)
        assertEquals(2, preferences.sideNavIconAlignment().get())

        viewModel.onEvent(SettingsEvent.SideNavExpandedChanged(false))
        assertFalse(viewModel.state.value.isSideNavExpanded)
        assertFalse(preferences.sideNavExpanded().get())
    }

    @Test
    fun `loads and persists the extension installer`() {
        preferences.extensionInstaller().set(EXTENSION_INSTALLER_PRIVATE)

        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        assertEquals(EXTENSION_INSTALLER_PRIVATE, viewModel.state.value.extensionInstaller)

        viewModel.onEvent(SettingsEvent.ExtensionInstallerChanged(EXTENSION_INSTALLER_SHIZUKU))
        assertEquals(EXTENSION_INSTALLER_SHIZUKU, viewModel.state.value.extensionInstaller)
        assertEquals(EXTENSION_INSTALLER_SHIZUKU, preferences.extensionInstaller().get())
        assertFalse(viewModel.state.value.isShizukuDialogVisible)

        viewModel.onEvent(SettingsEvent.ExtensionInstallerChanged(EXTENSION_INSTALLER_PACKAGE_INSTALLER))
        assertEquals(EXTENSION_INSTALLER_PACKAGE_INSTALLER, preferences.extensionInstaller().get())
    }

    @Test
    fun `keeps the installer and explains when shizuku is missing`() {
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { false })

        viewModel.onEvent(SettingsEvent.ExtensionInstallerChanged(EXTENSION_INSTALLER_SHIZUKU))
        assertTrue(viewModel.state.value.isShizukuDialogVisible)
        assertEquals(EXTENSION_INSTALLER_PACKAGE_INSTALLER, viewModel.state.value.extensionInstaller)
        assertEquals(EXTENSION_INSTALLER_PACKAGE_INSTALLER, preferences.extensionInstaller().get())

        viewModel.onEvent(SettingsEvent.ShizukuDialogDismissed)
        assertFalse(viewModel.state.value.isShizukuDialogVisible)

        // Private needs no app on the device.
        viewModel.onEvent(SettingsEvent.ExtensionInstallerChanged(EXTENSION_INSTALLER_PRIVATE))
        assertEquals(EXTENSION_INSTALLER_PRIVATE, preferences.extensionInstaller().get())
    }

    @Test
    fun `shows the silent install note only below android 12 for shizuku and private`() {
        val old = SettingsUiState(isBelowAndroid12 = true)

        assertFalse(old.isSilentInstallNoteVisible)
        assertTrue(old.copy(extensionInstaller = EXTENSION_INSTALLER_SHIZUKU).isSilentInstallNoteVisible)
        assertTrue(old.copy(extensionInstaller = EXTENSION_INSTALLER_PRIVATE).isSilentInstallNoteVisible)
        assertFalse(SettingsUiState(extensionInstaller = EXTENSION_INSTALLER_PRIVATE).isSilentInstallNoteVisible)
    }
}
