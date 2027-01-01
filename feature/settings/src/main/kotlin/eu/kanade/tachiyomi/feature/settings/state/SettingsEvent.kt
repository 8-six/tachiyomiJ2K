package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.core.designsystem.theme.ThemeColorSpec
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.ThemePaletteStyle
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.GroupType
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls

sealed interface SettingsEvent {
    sealed interface General : SettingsEvent

    sealed interface Navigation : SettingsEvent

    sealed interface Appearance : SettingsEvent

    /** Motion, size, palette and navigation bar shape. */
    sealed interface Comfort : Appearance

    data class AnimationSpeedChanged(
        val percent: Int,
    ) : Comfort

    data class DisplayScaleChanged(
        val percent: Int,
    ) : Comfort

    data class FloatingNavBarChanged(
        val isEnabled: Boolean,
    ) : Comfort

    data class PaletteStyleChanged(
        val style: ThemePaletteStyle,
    ) : Comfort

    data class ColorSpecChanged(
        val spec: ThemeColorSpec,
    ) : Comfort

    sealed interface DetailsPage : SettingsEvent

    sealed interface Browse : SettingsEvent

    /** The Auto-updates rows of the General page, which [SettingsAppUpdateState] holds. */
    sealed interface AppUpdate : SettingsEvent

    /** The Browse rows beside the installer, which [SettingsBrowseState] holds. */
    sealed interface BrowseRow : Browse

    /** The rows of the Downloads page. */
    sealed interface Downloads : SettingsEvent

    /** The automatic backup rows of the Backup and restore page. */
    sealed interface Backup : SettingsEvent

    sealed interface Library : SettingsEvent

    /** The rows that say how the library shows its categories. */
    sealed interface LibraryCategories : Library

    /** The global update rows of the Library page. */
    sealed interface LibraryUpdate : Library

    /** The rows of the Recents page that hold a value. */
    sealed interface Recents : SettingsEvent

    /** The rows of the Reader page; each writes the reader default that new entries start with. */
    sealed interface Reader : SettingsEvent

    /** The rows of the Reader page's Novel tab; each writes a `novel_*` key that the novel reader reads. */
    sealed interface NovelReader : SettingsEvent

    /** The app lock and secure screen rows of the Security page, which [SettingsSecurityState] holds. */
    sealed interface Security : SettingsEvent

    data class AppLockChanged(
        val isEnabled: Boolean,
    ) : Security

    /** [minutes] is one of [LOCK_AFTER_MINUTES]. */
    data class LockAfterChanged(
        val minutes: Int,
    ) : Security

    data class SecureScreenChanged(
        val mode: PreferenceValues.SecureScreenMode,
    ) : Security

    data class DayCollapseChanged(
        val isEnabled: Boolean,
    ) : Recents

    data class RecentsDownloadButtonChanged(
        val shown: ShowRecentsDls,
    ) : Recents

    data class FetchSortChanged(
        val isEnabled: Boolean,
    ) : Recents

    data class HistoryGroupingChanged(
        val grouping: GroupType,
    ) : Recents

    data class HistoryCollapseChanged(
        val isEnabled: Boolean,
    ) : Recents

    data object HistoryClearConfirmed : SettingsEvent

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

    /** The Security page's row; the update and download notifiers read it. */
    data class HideNotificationContentChanged(
        val isEnabled: Boolean,
    ) : General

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

    /** Sets the light and the dark theme together; the mode stays. */
    data class ThemeChanged(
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

    /** Asks before J2K's "Revoke trusted unknown extensions" forgets every trust decision. */
    data object RevokeTrustRequested : Browse

    data object RevokeTrustDismissed : Browse

    /** The view model clears the trusted extensions; extensions already loaded stay until the app restarts. */
    data object RevokeTrustConfirmed : Browse

    /** Opens the extension repositories page; the screen handles it, the state does not change. */
    data object ExtensionReposRequested : SettingsEvent

    /** Opens the library duplicates page; the screen handles it, the state does not change. */
    data object FindDuplicatesRequested : SettingsEvent

    /** Opens the library's display options over the settings; the screen handles it, the state does not change. */
    data object LibraryDisplayRequested : SettingsEvent

    /** Opens J2K's migration sources page; the screen handles it, the state does not change. */
    data object SourceMigrationRequested : SettingsEvent

    /** [value] is J2K's stored choice, see [APP_AUTO_UPDATE_WIFI]. */
    data class AppAutoUpdateChanged(
        val value: Int,
    ) : AppUpdate

    data class NightlyChanged(
        val isEnabled: Boolean,
    ) : AppUpdate

    data class BetaChanged(
        val isEnabled: Boolean,
    ) : AppUpdate

    /** The user turned betas on: J2K shows its warning first and enrolls only on OK. */
    data object BetaWarningRequested : AppUpdate

    data object BetaWarningDismissed : AppUpdate

    data class BrowseToggleChanged(
        val toggle: SettingsBrowseToggle,
        val isEnabled: Boolean,
    ) : BrowseRow

    /** J2K's "Clear history" of the browse search history; saved searches stay. */
    data object SearchHistoryCleared : BrowseRow

    /** [value] is J2K's stored choice, see [AUTO_UPDATE_EXTENSIONS_WIFI]. */
    data class AutoUpdateExtensionsChanged(
        val value: Int,
    ) : BrowseRow

    /** [value] is what the preference stores for the row [choice] names. */
    data class BrowseChoiceChanged(
        val choice: SettingsBrowseChoice,
        val value: Int,
    ) : BrowseRow

    /** J2K writes the pinned catalogues into `migrate_sources` and offers Undo on the snackbar. */
    data object MatchPinnedSourcesRequested : BrowseRow

    /** J2K writes the enabled catalogue sources into `migrate_sources` and offers Undo on the snackbar. */
    data object MatchEnabledSourcesRequested : BrowseRow

    /** The match row wrote [sources] into `migrate_sources`; [previous] is what Undo puts back. */
    data class MigrationSourcesMatched(
        val sources: String,
        val previous: String,
    ) : BrowseRow

    data class MigrationSourcesUndo(
        val id: Long,
        val previous: String,
    ) : BrowseRow

    data class MigrationSourcesNoticeDismissed(
        val id: Long,
    ) : BrowseRow

    data class DownloadToggleChanged(
        val toggle: SettingsDownloadToggle,
        val isEnabled: Boolean,
    ) : Downloads

    /** [value] is one of [SettingsDownloadChoice.values]. */
    data class DownloadChoiceChanged(
        val choice: SettingsDownloadChoice,
        val value: Int,
    ) : Downloads

    /** Category ids as strings that remove after read skips. */
    data class RemoveExcludedCategoriesChanged(
        val values: Set<String>,
    ) : Downloads

    /** Category ids as strings; no included category downloads new chapters of every category, as in J2K. */
    data class DownloadNewCategoriesChanged(
        val included: Set<String>,
        val excluded: Set<String>,
    ) : Downloads

    /** [value] is one of [SettingsBackupChoice.values]. */
    data class BackupChoiceChanged(
        val choice: SettingsBackupChoice,
        val value: Int,
    ) : Backup

    /** The folder the system picker returned; the page has already taken the permission to keep writing to it. */
    data class BackupLocationChanged(
        val uri: String,
    ) : Backup

    /** Opens the download storage page, which picks the folder; the screen handles it, the state does not change. */
    data object DownloadLocationRequested : SettingsEvent

    /** Opens the download storage page from the storage usage row; the screen handles it, as the location row. */
    data object StorageUsageRequested : SettingsEvent

    /** Sizes the downloads again, as the Downloads page opens or comes back from the storage page. */
    data object DownloadUsageRequested : SettingsEvent

    data class RemoveArticlesChanged(
        val isEnabled: Boolean,
    ) : Library

    /** J2K's `chapter_name_format`: 0 as the source names them, 1 number and title, 2 consistent. */
    data class ChapterNameFormatChanged(
        val value: Int,
    ) : Library

    /** J2K's `auto_reread`: 0 disabled, 1 always ask, 2 reset automatically. */
    data class AutoRereadChanged(
        val value: Int,
    ) : Library

    data class SmartScanlatorMergeChanged(
        val isEnabled: Boolean,
    ) : Library

    data class SearchSuggestionsChanged(
        val isEnabled: Boolean,
    ) : Library

    /** A search with one category on screen also looks in the others. */
    data class SearchInAllCategoriesChanged(
        val isEnabled: Boolean,
    ) : LibraryCategories

    data class EmptyCategoriesInFilterChanged(
        val isEnabled: Boolean,
    ) : LibraryCategories

    /** The folded groups of a library grouped by source, status and so on go after the open ones. */
    data class DynamicCollapsedAtBottomChanged(
        val isEnabled: Boolean,
    ) : LibraryCategories

    /** Holds `MARK_DUPLICATE_CHAPTER_READ_*` values. */
    data class MarkDuplicateReadChanged(
        val values: Set<String>,
    ) : Library

    data class SubcategoryIncludedChanged(
        val isEnabled: Boolean,
    ) : Library

    /** A category id, 0 for the default category, or [DEFAULT_CATEGORY_LAST_USED] or [DEFAULT_CATEGORY_ALWAYS_ASK]. */
    data class DefaultCategoryChanged(
        val value: Int,
    ) : Library

    /** Hours between automatic library updates; 0 turns them off. */
    data class UpdateIntervalChanged(
        val hours: Int,
    ) : LibraryUpdate

    /** Holds `DEVICE_*` values. */
    data class UpdateDeviceRestrictionsChanged(
        val values: Set<String>,
    ) : LibraryUpdate

    /** Holds `MANGA_*` values. */
    data class UpdateEntryRestrictionsChanged(
        val values: Set<String>,
    ) : LibraryUpdate

    /** Category ids as strings; a category in neither set follows the included ones, as in J2K. */
    data class UpdateCategoriesChanged(
        val included: Set<String>,
        val excluded: Set<String>,
    ) : LibraryUpdate

    data class RefreshCoversChanged(
        val isEnabled: Boolean,
    ) : LibraryUpdate

    data class WebhookChanged(
        val isEnabled: Boolean,
    ) : LibraryUpdate

    /** J2K stores a blank URL as its unset default. */
    data class WebhookUrlChanged(
        val url: String,
    ) : LibraryUpdate

    data class ReaderToggleChanged(
        val toggle: SettingsReaderToggle,
        val isEnabled: Boolean,
    ) : Reader

    /** [value] is what the preference stores, or the ordinal for the rows [SettingsReaderChoice] names. */
    data class ReaderChoiceChanged(
        val choice: SettingsReaderChoice,
        val value: Int,
    ) : Reader

    /** [values] is the whole stored set, the values the row does not offer included. */
    data class ReaderSetChanged(
        val set: SettingsReaderSet,
        val values: Set<String>,
    ) : Reader

    /** A `.cube` document picked for the reader's colour LUT; the view model imports it. */
    data class ReaderLutFileChosen(
        val uri: String,
    ) : Reader

    /** The import of a picked LUT ended: [name] is the file's name, or null when it was not a usable LUT. */
    data class ReaderLutImported(
        val name: String?,
    ) : Reader

    data class NovelToggleChanged(
        val toggle: SettingsNovelToggle,
        val isEnabled: Boolean,
    ) : NovelReader

    /** [value] is what the preference stores. */
    data class NovelChoiceChanged(
        val choice: SettingsNovelChoice,
        val value: Int,
    ) : NovelReader

    /** [value] is the opaque ARGB color, or 0 for the automatic text color. */
    data class NovelColorChanged(
        val color: SettingsNovelColor,
        val value: Int,
    ) : NovelReader

    /** [name] is what `novel_font` stores: a name of [NOVEL_FONT_NAMES] or [SettingsNovelFont.preferenceValue]. */
    data class NovelFontChanged(
        val name: String,
    ) : NovelReader

    data class NovelFontsLoaded(
        val fonts: List<SettingsNovelFont>,
    ) : NovelReader

    /** The import of a picked file ended; a good one becomes the reader's font, as in J2K. */
    data class NovelFontImported(
        val result: SettingsNovelFontImport,
    ) : NovelReader

    /** The font [name] is gone; text that used it goes back to the default font. */
    data class NovelFontDeleted(
        val name: String,
    ) : NovelReader

    /** Work on the imported font files, which [SettingsNovelFontActions] runs. */
    sealed interface NovelFontFile : SettingsEvent

    /** Reads the imported fonts, as the Novel tab opens or comes back. */
    data object NovelFontsRequested : NovelFontFile

    data class NovelFontFileChosen(
        val uri: String,
    ) : NovelFontFile

    data class NovelFontDeleteRequested(
        val name: String,
    ) : NovelFontFile

    /** Reads the categories again, as the Library page opens or its categories change. */
    data object CategoriesRequested : SettingsEvent

    /** Opens the library's categories; the screen handles it, the state does not change. */
    data object EditCategories : SettingsEvent

    data class SearchQueryChanged(
        val query: String,
    ) : SettingsEvent

    /** Puts back the default of the row with this [SettingsItem.key]. */
    data class RestoreDefault(
        val key: String,
    ) : SettingsEvent

    /** Opens the system notification settings of the app; the screen handles it, the state does not change. */
    data object ManageNotifications : SettingsEvent
}
