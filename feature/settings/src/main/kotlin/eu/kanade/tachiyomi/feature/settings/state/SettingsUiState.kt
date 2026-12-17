package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.PreferenceValues

@Immutable
data class SettingsUiState(
    val startingTab: Int = 0,
    val isBackToStart: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val novelsTab: Int = PreferenceValues.NOVELS_TAB_AUTO,
    val isBottomNavAutoHideEnabled: Boolean = true,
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
    val density: ThemeDensity = ThemeDensity.SPACIOUS,
    val isReduceMotion: Boolean = false,
    val extensionInstaller: Int = EXTENSION_INSTALLER_PACKAGE_INSTALLER,
    val isShizukuDialogVisible: Boolean = false,
    val isBelowAndroid12: Boolean = false,
) {
    // Below Android 12 only Shizuku and private installs update extensions without a prompt, as J2K explains there.
    val isSilentInstallNoteVisible: Boolean
        get() = isBelowAndroid12 && extensionInstaller != EXTENSION_INSTALLER_PACKAGE_INSTALLER
}

fun SettingsUiState.reduce(event: SettingsEvent): SettingsUiState =
    when (event) {
        is SettingsEvent.General -> reduceGeneral(event)
        is SettingsEvent.Navigation -> reduceNavigation(event)
        is SettingsEvent.Appearance -> reduceAppearance(event)
        is SettingsEvent.Browse -> reduceBrowse(event)
    }

private fun SettingsUiState.reduceGeneral(event: SettingsEvent.General): SettingsUiState =
    when (event) {
        is SettingsEvent.StartingTabChanged -> copy(startingTab = event.value)
        is SettingsEvent.BackToStartChanged -> copy(isBackToStart = event.isEnabled)
        is SettingsEvent.AppLanguageChanged -> copy(appLanguage = event.language)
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
    }

private fun SettingsUiState.reduceAppearance(event: SettingsEvent.Appearance): SettingsUiState =
    when (event) {
        is SettingsEvent.LightThemeChanged -> copy(lightTheme = event.theme)
        is SettingsEvent.DarkThemeChanged -> copy(darkTheme = event.theme)
        is SettingsEvent.NightModeChanged -> copy(nightMode = event.mode)
        is SettingsEvent.AmoledChanged -> copy(isAmoled = event.isEnabled)
        is SettingsEvent.ContrastChanged -> copy(contrast = event.contrast)
        is SettingsEvent.CornersChanged -> copy(corners = event.corners)
        is SettingsEvent.FontChanged -> copy(font = event.font)
        is SettingsEvent.DensityChanged -> copy(density = event.density)
        is SettingsEvent.ReduceMotionChanged -> copy(isReduceMotion = event.isEnabled)
    }

private fun SettingsUiState.reduceBrowse(event: SettingsEvent.Browse): SettingsUiState =
    when (event) {
        is SettingsEvent.ExtensionInstallerChanged -> copy(extensionInstaller = event.value)
        SettingsEvent.ShizukuMissing -> copy(isShizukuDialogVisible = true)
        SettingsEvent.ShizukuDialogDismissed -> copy(isShizukuDialogVisible = false)
    }
