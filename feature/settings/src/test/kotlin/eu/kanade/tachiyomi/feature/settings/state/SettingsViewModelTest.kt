package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import android.os.Looper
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
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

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
    fun `the extension stores row follows the store count`() {
        val count = MutableStateFlow(2)
        val viewModel =
            SettingsViewModel(
                preferences = preferences,
                shizuku = ShizukuInstallCheck { true },
                stores = SettingsExtensionStores { count },
            )

        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(2, viewModel.state.value.extensionStoreCount)

        count.value = 0
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(0, viewModel.state.value.extensionStoreCount)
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
        assertEquals(ThemeDensity.COMFORTABLE, state.density)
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

        viewModel.onEvent(SettingsEvent.ThemeChanged(Themes.LIME))
        assertEquals(Themes.LIME, viewModel.state.value.lightTheme)
        assertEquals(Themes.LIME, viewModel.state.value.darkTheme)
        assertEquals(Themes.LIME.name, preferences.lightTheme().get())
        assertEquals(Themes.LIME.name, preferences.darkTheme().get())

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

    @Test
    fun `general details and navigation additions persist`() {
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        viewModel.onEvent(SettingsEvent.DateFormatChanged("yyyy-MM-dd"))
        viewModel.onEvent(SettingsEvent.SeriesShortcutsChanged(false))
        viewModel.onEvent(SettingsEvent.SourcesShortcutsChanged(false))
        viewModel.onEvent(SettingsEvent.ChapterShortcutsChanged(false))
        viewModel.onEvent(SettingsEvent.NavLabelsChanged(2))
        viewModel.onEvent(SettingsEvent.LargeToolbarChanged(false))
        viewModel.onEvent(SettingsEvent.SettingsIconsChanged(false))
        viewModel.onEvent(SettingsEvent.MangaDetailsThemeChanged(false))
        viewModel.onEvent(SettingsEvent.DescriptionImagesChanged(false))
        viewModel.onEvent(SettingsEvent.ChapterMissingWarningsChanged(false))

        assertEquals("yyyy-MM-dd", preferences.dateFormatPreference().get())
        assertFalse(preferences.showSeriesInShortcuts().get())
        assertFalse(preferences.showSourcesInShortcuts().get())
        assertFalse(preferences.openChapterInShortcuts().get())
        assertEquals(2, preferences.navLabels().get())
        assertFalse(preferences.useLargeToolbar().get())
        assertFalse(preferences.settingsIcons().get())
        assertFalse(preferences.themeMangaDetails().get())
        assertFalse(preferences.renderDescriptionImages().get())
        assertFalse(preferences.showChapterMissingWarnings().get())

        val state = viewModel.state.value

        assertEquals("yyyy-MM-dd", state.dateFormat)
        assertFalse(state.isSeriesInShortcuts)
        assertEquals(2, state.navLabels)
        assertFalse(state.isSettingsIconsVisible)
        assertFalse(state.isChapterMissingWarningShown)
    }

    @Test
    fun `the defaults of the state are the preference defaults`() {
        val loaded = SettingsViewModel(preferences, ShizukuInstallCheck { true }).state.value
        val defaults = SettingsUiState()

        assertEquals(
            defaults.copy(
                lightTheme = loaded.lightTheme,
                darkTheme = loaded.darkTheme,
                isBelowAndroid12 = loaded.isBelowAndroid12,
                isBelowAndroid13 = loaded.isBelowAndroid13,
                isDynamicColorAvailable = loaded.isDynamicColorAvailable,
                dateSampleMillis = loaded.dateSampleMillis,
                // The default download and backup folders sit in the device's storage, so only the device knows them.
                downloads = defaults.downloads.copy(location = loaded.downloads.location),
                backup = defaults.backup.copy(location = loaded.backup.location, isFileLocation = true),
                // The HDR and LUT rows depend on the device's Android version.
                reader =
                    defaults.reader.copy(
                        isHdrAvailable = loaded.reader.isHdrAvailable,
                        isLutAvailable = loaded.reader.isLutAvailable,
                    ),
            ),
            loaded,
        )
        assertTrue(loaded.modifiedKeys.isEmpty())
    }

    @Test
    fun `changed settings are marked until they hold their default again`() {
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        viewModel.onEvent(SettingsEvent.BackToStartChanged(false))
        viewModel.onEvent(SettingsEvent.ContrastChanged(ThemeContrast.HIGH))

        assertEquals(
            setOf(SettingsItems.backToStart.key, SettingsItems.contrast.key),
            viewModel.state.value.modifiedKeys,
        )

        // Stored but equal to the default is not a change.
        viewModel.onEvent(SettingsEvent.BackToStartChanged(true))

        assertTrue(preferences.backReturnsToStart().isSet())
        assertEquals(setOf(SettingsItems.contrast.key), viewModel.state.value.modifiedKeys)
    }

    @Test
    fun `restoring a default deletes the stored value and reloads it`() {
        preferences.colorContrast().set(2)
        preferences.uiDensity().set(2)

        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        viewModel.onEvent(SettingsEvent.SearchOpened)
        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsItems.contrast.key))

        assertFalse(preferences.colorContrast().isSet())
        assertEquals(ThemeContrast.STANDARD, viewModel.state.value.contrast)
        assertEquals(ThemeDensity.COMPACT, viewModel.state.value.density)
        assertEquals(setOf(SettingsItems.density.key), viewModel.state.value.modifiedKeys)
        // What the page shows besides the preferences stays.
        assertTrue(viewModel.state.value.isSearchOpen)
    }

    @Test
    fun `restoring the theme mode follows the system again`() {
        preferences.nightMode().set(2)

        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsItems.nightMode.key))

        assertEquals(ThemeNightMode.FOLLOW_SYSTEM, viewModel.state.value.nightMode)
        assertFalse(preferences.nightMode().isSet())
    }

    @Test
    fun `picking a theme keeps the mode and restoring it resets both halves`() {
        preferences.nightMode().set(2)

        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        viewModel.onEvent(SettingsEvent.ThemeChanged(Themes.TOKYO_NIGHT))

        assertEquals(2, preferences.nightMode().get())
        assertTrue(SettingsItems.colorTheme.key in viewModel.state.value.modifiedKeys)

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsItems.colorTheme.key))

        assertFalse(preferences.lightTheme().isSet())
        assertFalse(preferences.darkTheme().isSet())
        assertFalse(SettingsItems.colorTheme.key in viewModel.state.value.modifiedKeys)
        assertEquals(viewModel.state.value.defaultTheme, viewModel.state.value.pickedTheme)
    }

    @Test
    fun `a stored light and dark theme that differ stay until a theme is picked`() {
        preferences.darkTheme().set(Themes.TOKYO_NIGHT.name)

        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        // The dark theme alone is changed, and the one row marks it.
        assertTrue(SettingsItems.colorTheme.key in viewModel.state.value.modifiedKeys)
        assertNull(viewModel.state.value.pickedTheme)

        viewModel.onEvent(SettingsEvent.NightModeChanged(ThemeNightMode.DARK))

        assertFalse(preferences.lightTheme().isSet())
        assertEquals(Themes.TOKYO_NIGHT.name, preferences.darkTheme().get())

        viewModel.onEvent(SettingsEvent.ThemeChanged(Themes.LAVENDER))

        assertEquals(Themes.LAVENDER, viewModel.state.value.pickedTheme)
    }

    @Test
    fun `a theme without a dark half takes the default theme at night`() {
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        viewModel.onEvent(SettingsEvent.ThemeChanged(Themes.YOTSUBA))

        assertEquals(Themes.YOTSUBA, viewModel.state.value.pickedTheme)
        assertEquals(Themes.YOTSUBA.name, preferences.lightTheme().get())
        assertEquals(viewModel.state.value.defaultTheme.name, preferences.darkTheme().get())
    }

    @Test
    fun `a change made on another settings page reaches this one`() {
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        preferences.settingsIcons().set(false)
        shadowOf(Looper.getMainLooper()).idle()

        assertFalse(viewModel.state.value.isSettingsIconsVisible)
        assertEquals(setOf(SettingsItems.settingsIcons.key), viewModel.state.value.modifiedKeys)
    }

    @Test
    fun `search events open filter and close the search`() {
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        viewModel.onEvent(SettingsEvent.SearchOpened)
        viewModel.onEvent(SettingsEvent.SearchQueryChanged("theme"))
        assertTrue(viewModel.state.value.isSearchOpen)
        assertEquals("theme", viewModel.state.value.searchQuery)

        viewModel.onEvent(SettingsEvent.SearchClosed)
        assertFalse(viewModel.state.value.isSearchOpen)
        assertEquals("", viewModel.state.value.searchQuery)
    }
}
