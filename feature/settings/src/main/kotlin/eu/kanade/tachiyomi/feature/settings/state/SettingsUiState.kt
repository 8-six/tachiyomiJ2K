package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeColorSpec
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.ThemePaletteStyle
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.PreferenceValues

/** The defaults of the preference fields are J2K's, so `SettingsUiState()` also tells the screens each default. */
@Immutable
data class SettingsUiState(
    val startingTab: Int = 0,
    val isBackToStart: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val dateFormat: String = "",
    val isSeriesInShortcuts: Boolean = true,
    val isSourcesInShortcuts: Boolean = true,
    val isChapterOpenedFromShortcuts: Boolean = true,
    val isNotificationContentHidden: Boolean = false,
    val novelsTab: Int = PreferenceValues.NOVELS_TAB_AUTO,
    val isBottomNavAutoHideEnabled: Boolean = true,
    val navLabels: Int = 0,
    val sideNavMode: PreferenceValues.SideNavMode = PreferenceValues.SideNavMode.DEFAULT,
    val sideNavIconAlignment: Int = 1,
    val isSideNavExpanded: Boolean = true,
    val lightTheme: Themes = Themes.MONET,
    val darkTheme: Themes = Themes.MONET,
    val nightMode: ThemeNightMode = ThemeNightMode.FOLLOW_SYSTEM,
    val isAmoled: Boolean = false,
    val contrast: ThemeContrast = ThemeContrast.STANDARD,
    val corners: ThemeCorners = ThemeCorners.ROUNDED,
    val font: ThemeFont = ThemeFont.SYSTEM,
    val density: ThemeDensity = ThemeDensity.COMFORTABLE,
    val isReduceMotion: Boolean = false,
    val animationSpeed: Int = 100,
    val displayScale: Int = 100,
    val isFloatingNavBar: Boolean = false,
    val paletteStyle: ThemePaletteStyle = ThemePaletteStyle.ORIGINAL,
    val colorSpec: ThemeColorSpec = ThemeColorSpec.SPEC_2021,
    val isLargeToolbar: Boolean = true,
    val isSettingsIconsVisible: Boolean = true,
    val isMangaDetailsThemed: Boolean = true,
    val isDescriptionImagesRendered: Boolean = true,
    val isChapterMissingWarningShown: Boolean = true,
    val extensionInstaller: Int = EXTENSION_INSTALLER_PACKAGE_INSTALLER,
    // J2K's "N stores" under Extension stores; none shows no summary.
    val extensionStoreCount: Int = 0,
    val library: SettingsLibraryState = SettingsLibraryState(),
    val recents: SettingsRecentsState = SettingsRecentsState(),
    val reader: SettingsReaderState = SettingsReaderState(),
    val novel: SettingsNovelState = SettingsNovelState(),
    val downloads: SettingsDownloadState = SettingsDownloadState(),
    val backup: SettingsBackupState = SettingsBackupState(),
    val browse: SettingsBrowseState = SettingsBrowseState(),
    val security: SettingsSecurityState = SettingsSecurityState(),
    val appUpdate: SettingsAppUpdateState = SettingsAppUpdateState(),
    val isShizukuDialogVisible: Boolean = false,
    val isRevokeTrustDialogVisible: Boolean = false,
    val isBelowAndroid12: Boolean = false,
    val isBelowAndroid13: Boolean = false,
    val isDynamicColorAvailable: Boolean = false,
    /** The day the date format choices show as examples, in epoch milliseconds. */
    val dateSampleMillis: Long = 0L,
    val isSearchOpen: Boolean = false,
    val searchQuery: String = "",
    /** [SettingsItem.key]s whose stored value differs from the default. */
    val modifiedKeys: Set<String> = emptySet(),
) {
    // Like J2K, Monet is offered only where dynamic color works, and it is then the default theme.
    val themeChoices: List<Themes>
        get() = Themes.entries.filter { theme -> theme != Themes.MONET || isDynamicColorAvailable }

    val defaultTheme: Themes
        get() = if (isDynamicColorAvailable) Themes.MONET else Themes.DEFAULT

    /** The theme the picker marks; null while the stored light and dark themes are not one choice of it. */
    val pickedTheme: Themes?
        get() = lightTheme.takeIf { theme -> theme in themeChoices && darkTheme == darkThemeFor(theme) }

    // Below Android 12 only Shizuku and private installs update extensions without a prompt, as J2K explains there.
    val isSilentInstallNoteVisible: Boolean
        get() = isBelowAndroid12 && extensionInstaller != EXTENSION_INSTALLER_PACKAGE_INSTALLER

    // J2K's canAutoInstallUpdates: the package installer updates without a prompt only from Android 12.
    val isAutoUpdateAvailable: Boolean
        get() = !isBelowAndroid12 || extensionInstaller != EXTENSION_INSTALLER_PACKAGE_INSTALLER
}

/** The dark half of [theme]: J2K has no dark Yotsuba, so that one takes the default theme at night. */
fun SettingsUiState.darkThemeFor(theme: Themes): Themes = if (theme.isFollowingSystem) theme else defaultTheme

// One flat branch per event family; each family reduces in its own function.
@Suppress("CyclomaticComplexMethod")
fun SettingsUiState.reduce(event: SettingsEvent): SettingsUiState =
    when (event) {
        is SettingsEvent.General -> reduceGeneral(event)

        is SettingsEvent.Navigation -> reduceNavigation(event)

        is SettingsEvent.Appearance -> reduceAppearance(event)

        is SettingsEvent.DetailsPage -> reduceDetailsPage(event)

        is SettingsEvent.Browse -> reduceBrowse(event)

        is SettingsEvent.Library -> copy(library = library.reduce(event))

        is SettingsEvent.Recents -> copy(recents = recents.reduce(event))

        is SettingsEvent.Reader -> copy(reader = reader.reduce(event))

        is SettingsEvent.NovelReader -> copy(novel = novel.reduce(event))

        is SettingsEvent.Downloads -> copy(downloads = downloads.reduce(event))

        is SettingsEvent.Backup -> copy(backup = backup.reduce(event))

        is SettingsEvent.AppUpdate -> copy(appUpdate = appUpdate.reduce(event))

        is SettingsEvent.Search -> reduceSearch(event)

        is SettingsEvent.Security -> copy(security = security.reduce(event))

        is SettingsEvent.RestoreDefault,
        is SettingsEvent.NovelFontFile,
        SettingsEvent.ManageNotifications,
        SettingsEvent.CategoriesRequested,
        SettingsEvent.EditCategories,
        SettingsEvent.DownloadLocationRequested,
        SettingsEvent.StorageUsageRequested,
        SettingsEvent.DownloadUsageRequested,
        SettingsEvent.ExtensionReposRequested,
        SettingsEvent.FindDuplicatesRequested,
        SettingsEvent.LibraryDisplayRequested,
        SettingsEvent.SourceMigrationRequested,
        SettingsEvent.HistoryClearConfirmed,
        -> this
    }

private fun SettingsUiState.reduceGeneral(event: SettingsEvent.General): SettingsUiState =
    when (event) {
        is SettingsEvent.StartingTabChanged -> copy(startingTab = event.value)
        is SettingsEvent.BackToStartChanged -> copy(isBackToStart = event.isEnabled)
        is SettingsEvent.AppLanguageChanged -> copy(appLanguage = event.language)
        is SettingsEvent.DateFormatChanged -> copy(dateFormat = event.pattern)
        is SettingsEvent.SeriesShortcutsChanged -> copy(isSeriesInShortcuts = event.isEnabled)
        is SettingsEvent.SourcesShortcutsChanged -> copy(isSourcesInShortcuts = event.isEnabled)
        is SettingsEvent.ChapterShortcutsChanged -> copy(isChapterOpenedFromShortcuts = event.isEnabled)
        is SettingsEvent.HideNotificationContentChanged -> copy(isNotificationContentHidden = event.isEnabled)
    }

private fun SettingsUiState.reduceNavigation(event: SettingsEvent.Navigation): SettingsUiState =
    when (event) {
        is SettingsEvent.NovelsTabChanged -> {
            copy(novelsTab = event.value)
        }

        is SettingsEvent.HideBottomNavOnScrollChanged -> {
            copy(isBottomNavAutoHideEnabled = event.isEnabled)
        }

        is SettingsEvent.SideNavModeChanged -> {
            copy(sideNavMode = event.mode)
        }

        is SettingsEvent.SideNavIconAlignmentChanged -> {
            copy(sideNavIconAlignment = event.alignment)
        }

        is SettingsEvent.SideNavExpandedChanged -> {
            copy(isSideNavExpanded = event.isExpanded)
        }

        is SettingsEvent.NavLabelsChanged -> {
            copy(navLabels = event.value)
        }
    }

private fun SettingsUiState.reduceComfort(event: SettingsEvent.Comfort): SettingsUiState =
    when (event) {
        is SettingsEvent.AnimationSpeedChanged -> copy(animationSpeed = event.percent)
        is SettingsEvent.DisplayScaleChanged -> copy(displayScale = event.percent)
        is SettingsEvent.FloatingNavBarChanged -> copy(isFloatingNavBar = event.isEnabled)
        is SettingsEvent.PaletteStyleChanged -> copy(paletteStyle = event.style)
        is SettingsEvent.ColorSpecChanged -> copy(colorSpec = event.spec)
    }

private fun SettingsUiState.reduceAppearance(event: SettingsEvent.Appearance): SettingsUiState =
    when (event) {
        is SettingsEvent.Comfort -> {
            reduceComfort(event)
        }

        is SettingsEvent.ThemeChanged -> {
            copy(lightTheme = event.theme, darkTheme = darkThemeFor(event.theme))
        }

        is SettingsEvent.NightModeChanged -> {
            copy(nightMode = event.mode)
        }

        is SettingsEvent.AmoledChanged -> {
            copy(isAmoled = event.isEnabled)
        }

        is SettingsEvent.ContrastChanged -> {
            copy(contrast = event.contrast)
        }

        is SettingsEvent.CornersChanged -> {
            copy(corners = event.corners)
        }

        is SettingsEvent.FontChanged -> {
            copy(font = event.font)
        }

        is SettingsEvent.DensityChanged -> {
            copy(density = event.density)
        }

        is SettingsEvent.ReduceMotionChanged -> {
            copy(isReduceMotion = event.isEnabled)
        }

        is SettingsEvent.LargeToolbarChanged -> {
            copy(isLargeToolbar = event.isEnabled)
        }

        is SettingsEvent.SettingsIconsChanged -> {
            copy(isSettingsIconsVisible = event.isEnabled)
        }
    }

private fun SettingsUiState.reduceDetailsPage(event: SettingsEvent.DetailsPage): SettingsUiState =
    when (event) {
        is SettingsEvent.MangaDetailsThemeChanged -> copy(isMangaDetailsThemed = event.isEnabled)
        is SettingsEvent.DescriptionImagesChanged -> copy(isDescriptionImagesRendered = event.isEnabled)
        is SettingsEvent.ChapterMissingWarningsChanged -> copy(isChapterMissingWarningShown = event.isEnabled)
    }

private fun SettingsUiState.reduceBrowse(event: SettingsEvent.Browse): SettingsUiState =
    when (event) {
        is SettingsEvent.ExtensionInstallerChanged -> {
            copy(extensionInstaller = event.value)
        }

        SettingsEvent.ShizukuMissing -> {
            copy(isShizukuDialogVisible = true)
        }

        SettingsEvent.ShizukuDialogDismissed -> {
            copy(isShizukuDialogVisible = false)
        }

        SettingsEvent.RevokeTrustRequested -> {
            copy(isRevokeTrustDialogVisible = true)
        }

        SettingsEvent.RevokeTrustDismissed, SettingsEvent.RevokeTrustConfirmed -> {
            copy(
                isRevokeTrustDialogVisible = false,
            )
        }

        is SettingsEvent.BrowseRow -> {
            copy(browse = browse.reduce(event))
        }
    }

private fun SettingsUiState.reduceSearch(event: SettingsEvent.Search): SettingsUiState =
    when (event) {
        SettingsEvent.SearchOpened -> copy(isSearchOpen = true)
        is SettingsEvent.SearchQueryChanged -> copy(searchQuery = event.query)
        SettingsEvent.SearchClosed -> copy(isSearchOpen = false, searchQuery = "")
    }
