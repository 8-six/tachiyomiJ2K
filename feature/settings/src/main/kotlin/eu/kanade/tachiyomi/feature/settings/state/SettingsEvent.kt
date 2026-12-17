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

    sealed interface DetailsPage : SettingsEvent

    sealed interface Browse : SettingsEvent

    sealed interface Search : SettingsEvent

    data class StartingTabChanged(
        val value: Int,
    ) : General

    data class BackToStartChanged(
        val isEnabled: Boolean,
    ) : General

    data class AppLanguageChanged(
        val language: AppLanguage,
    ) : General

    /** [pattern] is a [java.text.SimpleDateFormat] pattern; empty uses the short system format. */
    data class DateFormatChanged(
        val pattern: String,
    ) : General

    data class SeriesShortcutsChanged(
        val isEnabled: Boolean,
    ) : General

    data class SourcesShortcutsChanged(
        val isEnabled: Boolean,
    ) : General

    data class ChapterShortcutsChanged(
        val isEnabled: Boolean,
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

    /** J2K's `ui_nav_labels`: 0 always, 1 selected only, 2 never. */
    data class NavLabelsChanged(
        val value: Int,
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

    /** Turning it off keeps the mode the app shows now, as J2K does; [isSystemDark] is that mode. */
    data class FollowSystemThemeChanged(
        val isEnabled: Boolean,
        val isSystemDark: Boolean,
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

    data class LargeToolbarChanged(
        val isEnabled: Boolean,
    ) : Appearance

    data class SettingsIconsChanged(
        val isEnabled: Boolean,
    ) : Appearance

    data class MangaDetailsThemeChanged(
        val isEnabled: Boolean,
    ) : DetailsPage

    data class DescriptionImagesChanged(
        val isEnabled: Boolean,
    ) : DetailsPage

    data class ChapterMissingWarningsChanged(
        val isEnabled: Boolean,
    ) : DetailsPage

    /** [value] is J2K's stored installer, one of the `EXTENSION_INSTALLER_*` values. */
    data class ExtensionInstallerChanged(
        val value: Int,
    ) : Browse

    /** The user picked Shizuku while it is not on the device: J2K keeps the installer and explains instead. */
    data object ShizukuMissing : Browse

    data object ShizukuDialogDismissed : Browse

    data object SearchOpened : Search

    data class SearchQueryChanged(
        val query: String,
    ) : Search

    data object SearchClosed : Search

    /** Puts back the default of the row with this [SettingsItem.key]. */
    data class RestoreDefault(
        val key: String,
    ) : SettingsEvent

    /** Opens the system notification settings of the app; the screen handles it, the state does not change. */
    data object ManageNotifications : SettingsEvent
}
