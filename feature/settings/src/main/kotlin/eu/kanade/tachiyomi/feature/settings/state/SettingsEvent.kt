package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.PreferenceValues

sealed interface SettingsEvent {
    sealed interface General : SettingsEvent

    sealed interface Navigation : SettingsEvent

    sealed interface Appearance : SettingsEvent

    sealed interface Browse : SettingsEvent

    data class StartingTabChanged(
        val value: Int,
    ) : General

    data class BackToStartChanged(
        val isEnabled: Boolean,
    ) : General

    data class AppLanguageChanged(
        val language: AppLanguage,
    ) : General

    data class NovelsTabChanged(
        val value: Int,
    ) : Navigation

    data class HideBottomNavOnScrollChanged(
        val isEnabled: Boolean,
    ) : Navigation

    data class SideNavModeChanged(
        val mode: PreferenceValues.SideNavMode,
    ) : Navigation

    data class SideNavIconAlignmentChanged(
        val alignment: Int,
    ) : Navigation

    data class SideNavExpandedChanged(
        val isExpanded: Boolean,
    ) : Navigation

    data class LightThemeChanged(
        val theme: Themes,
    ) : Appearance

    data class DarkThemeChanged(
        val theme: Themes,
    ) : Appearance

    data class NightModeChanged(
        val mode: ThemeNightMode,
    ) : Appearance

    data class AmoledChanged(
        val isEnabled: Boolean,
    ) : Appearance

    data class ContrastChanged(
        val contrast: ThemeContrast,
    ) : Appearance

    data class CornersChanged(
        val corners: ThemeCorners,
    ) : Appearance

    data class FontChanged(
        val font: ThemeFont,
    ) : Appearance

    data class DensityChanged(
        val density: ThemeDensity,
    ) : Appearance

    data class ReduceMotionChanged(
        val isEnabled: Boolean,
    ) : Appearance

    /** [value] is J2K's stored installer, one of the `EXTENSION_INSTALLER_*` values. */
    data class ExtensionInstallerChanged(
        val value: Int,
    ) : Browse

    /** The user picked Shizuku while it is not on the device: J2K keeps the installer and explains instead. */
    data object ShizukuMissing : Browse

    data object ShizukuDialogDismissed : Browse
}
