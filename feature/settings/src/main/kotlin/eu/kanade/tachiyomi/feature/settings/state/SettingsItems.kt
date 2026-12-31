package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.core.designsystem.R as DesignSystemR

/** Every row of the settings pages this module draws, in page order. Search indexes them from here. */
object SettingsItems {
    val startingTab = navigation(PreferenceKeys.STARTING_TAB, R.string.starting_screen)

    val backToStart =
        navigation(
            key = PreferenceKeys.BACK_TO_START,
            titleRes = R.string.back_to_start,
            summaryRes = R.string.pressing_back_to_start,
        )

    // An action, not a preference: it opens the system notification settings of the app.
    val manageNotifications =
        SettingsItem(
            key = "pref_manage_notifications",
            section = SettingsSection.SECURITY,
            titleRes = R.string.pref_manage_notifications,
            categoryRes = R.string.notifications,
        )

    val seriesShortcuts =
        shortcut(
            key = PreferenceKeys.SHOW_SERIES_IN_SHORTCUTS,
            titleRes = R.string.show_recent_series,
            summaryRes = R.string.includes_recently_read_updated_added,
        )

    val sourcesShortcuts =
        shortcut(
            key = PreferenceKeys.SHOW_SOURCES_IN_SHORTCUTS,
            titleRes = R.string.show_recent_sources,
        )

    val chapterShortcuts =
        shortcut(
            key = PreferenceKeys.OPEN_CHAPTER_IN_SHORTCUTS,
            titleRes = R.string.series_opens_new_chapters,
            summaryRes = R.string.no_new_chapters_open_details,
        )

    val dateFormat = locale(PreferenceKeys.DATE_FORMAT, R.string.date_format)

    val appLanguage = locale(PreferenceKeys.APP_LANGUAGE, R.string.language)

    // The picker writes J2K's light and dark theme together, so this row marks and restores `dark_theme` as well.
    val colorTheme = theme(PreferenceKeys.LIGHT_THEME, R.string.color_theme)

    val nightMode = theme(PreferenceKeys.NIGHT_MODE, R.string.theme_mode)

    val amoled = theme(PreferenceKeys.THEME_DARK_AMOLED, R.string.pure_black_dark_mode)

    val contrast = advancedLook("ui_color_contrast", DesignSystemR.string.color_contrast)

    val paletteStyle = advancedLook(key = "ui_palette_style", titleRes = R.string.palette_style)

    val colorSpec = advancedLook(key = "ui_color_spec", titleRes = R.string.color_spec)

    val corners = advancedLook("ui_corner_style", DesignSystemR.string.corner_style)

    val font =
        sizeAndMotion(
            key = "ui_app_font",
            titleRes = DesignSystemR.string.app_font,
            summaryRes = DesignSystemR.string.app_font_summary,
        )

    val largeToolbar =
        advancedLook(
            key = "use_large_toolbar",
            titleRes = R.string.expanded_toolbar,
            summaryRes = R.string.show_larger_toolbar,
        )

    val density = advancedLook("ui_density", DesignSystemR.string.ui_density)

    val reduceMotion =
        sizeAndMotion(
            key = "ui_reduce_motion",
            titleRes = DesignSystemR.string.reduce_motion,
            summaryRes = DesignSystemR.string.reduce_motion_summary,
        )

    val animationSpeed =
        sizeAndMotion(
            key = "ui_animation_speed",
            titleRes = R.string.animation_speed,
            summaryRes = R.string.animation_speed_summary,
        )

    val displayScale =
        sizeAndMotion(
            key = "ui_display_scale",
            titleRes = R.string.display_scale,
            summaryRes = R.string.display_scale_summary,
        )

    val floatingNavBar =
        navigation(
            key = "ui_floating_nav_bar",
            titleRes = R.string.floating_nav_bar,
            summaryRes = R.string.floating_nav_bar_summary,
        )

    val settingsIcons =
        advancedLook(
            key = "ui_settings_icons",
            titleRes = R.string.settings_icons,
            summaryRes = R.string.settings_icons_summary,
        )

    val mangaDetailsTheme = details(PreferenceKeys.THEME_MANGA_DETAILS, R.string.theme_buttons_based_on_cover)

    val descriptionImages =
        details(
            key = PreferenceKeys.RENDER_DESCRIPTION_IMAGES,
            titleRes = R.string.render_description_images,
            summaryRes = R.string.render_description_images_summary,
        )

    val chapterMissingWarnings =
        details(
            key = PreferenceKeys.SHOW_CHAPTER_MISSING_WARNINGS,
            titleRes = R.string.show_missing_chapters,
            summaryRes = R.string.show_missing_chapters_summary,
        )

    val hideBottomNav =
        navigation(
            key = PreferenceKeys.HIDE_BOTTOM_NAV_ON_SCROLL,
            titleRes = R.string.hide_bottom_nav,
            summaryRes = R.string.hides_on_scroll,
        )

    val navLabels = navigation("ui_nav_labels", R.string.nav_labels)

    val sideNavIconAlignment = navigation(PreferenceKeys.SIDE_NAV_ICON_ALIGNMENT, R.string.side_nav_icon_alignment)

    val sideNavMode =
        navigation(
            key = PreferenceKeys.SIDE_NAV_MODE,
            titleRes = R.string.use_side_navigation,
            summaryRes = R.string.by_default_side_nav_info,
        )

    val sideNavExpanded = navigation(PreferenceKeys.SIDE_NAV_EXPANDED, R.string.expand_side_navigation)

    val searchInAllCategories =
        library(
            key = "show_all_categories_when_searching_single_category",
            titleRes = R.string.search_in_all_categories,
            categoryRes = R.string.categories,
        )

    val emptyCategoriesInFilter =
        library(
            key = PreferenceKeys.SHOW_EMPTY_CATEGORIES_FILTERING,
            titleRes = R.string.empty_categories_in_filter,
            categoryRes = R.string.categories,
        )

    val dynamicCollapsedAtBottom =
        library(
            key = "collapsed_dynamic_at_bottom",
            titleRes = R.string.collapsed_dynamic_at_bottom,
            summaryRes = R.string.collapsed_dynamic_at_bottom_summary,
            categoryRes = R.string.categories,
        )

    val removeArticles =
        library(
            key = PreferenceKeys.REMOVE_ARTICLES,
            titleRes = R.string.sort_by_ignoring_articles,
            summaryRes = R.string.when_sorting_ignore_articles,
            categoryRes = R.string.organization,
        )

    val chapterNames = library("chapter_name_format", R.string.chapter_names, categoryRes = R.string.chapters)

    val autoReread =
        library(
            key = "auto_reread",
            titleRes = R.string.auto_reread,
            summaryRes = R.string.auto_reread_summary,
            categoryRes = R.string.chapters,
        )

    val smartScanlatorMerge =
        library(
            key = "smart_scanlator_merge",
            titleRes = R.string.smart_scanlator_merge,
            summaryRes = R.string.smart_scanlator_merge_summary,
            categoryRes = R.string.chapters,
        )

    val searchSuggestions =
        library(
            key = PreferenceKeys.SHOW_LIBRARY_SEARCH_SUGGESTIONS,
            titleRes = R.string.search_suggestions,
            summaryRes = R.string.search_tips_show_periodically,
            categoryRes = R.string.organization,
        )

    val markDuplicateRead =
        library(
            key = "mark_duplicate_read_chapter_read",
            titleRes = R.string.pref_mark_duplicate_read_chapter_read,
            categoryRes = R.string.chapters,
        )

    // An action, not a preference: it opens the library's display options, under J2K's key.
    val displayOptions =
        library(
            key = "library_display_options",
            titleRes = R.string.display_options,
            summaryRes = R.string.display_options_summary,
            categoryRes = R.string.organization,
        )

    // An action, not a preference: it opens the duplicates page, under J2K's key.
    val findDuplicates =
        library(
            key = "find_duplicates",
            titleRes = R.string.find_duplicates,
            summaryRes = R.string.find_duplicates_summary,
            categoryRes = R.string.organization,
        )

    // An action, not a preference: it opens the library's panel on its categories.
    val editCategories = library("edit_categories", R.string.edit_categories, categoryRes = R.string.categories)

    val includeSubcategories =
        library(
            key = PreferenceKeys.INCLUDE_SUBCATEGORY_MANGA,
            titleRes = R.string.include_subcategory_manga,
            summaryRes = R.string.include_subcategory_manga_summary,
            categoryRes = R.string.categories,
        )

    val defaultCategory =
        library(PreferenceKeys.DEFAULT_CATEGORY, R.string.default_category, categoryRes = R.string.categories)

    val updateInterval =
        library(
            key = PreferenceKeys.LIBRARY_UPDATE_INTERVAL,
            titleRes = R.string.library_update_frequency,
            categoryRes = R.string.global_updates,
        )

    val updateDeviceRestrictions =
        library(
            key = "library_update_restriction",
            titleRes = R.string.library_update_restriction,
            categoryRes = R.string.global_updates,
        )

    val updateEntryRestrictions =
        library(
            key = "library_update_manga_restriction",
            titleRes = R.string.pref_library_update_manga_restriction,
            categoryRes = R.string.global_updates,
        )

    val updateCategories =
        library(
            key = "library_update_categories",
            titleRes = R.string.library_update_categories,
            categoryRes = R.string.global_updates,
        )

    val refreshCovers =
        library(
            key = PreferenceKeys.REFRESH_COVERS_TOO,
            titleRes = R.string.auto_refresh_covers,
            summaryRes = R.string.auto_refresh_covers_summary,
            categoryRes = R.string.global_updates,
        )

    val webhook =
        library(
            key = "webhook_enabled",
            titleRes = R.string.webhook,
            summaryRes = R.string.webhook_summary,
            categoryRes = R.string.global_updates,
        )

    val webhookUrl =
        library(
            key = Preference.privateKey("webhook_url"),
            titleRes = R.string.webhook_url,
            categoryRes = R.string.global_updates,
        )

    val extensionInstaller =
        SettingsItem(
            key = "extension_installer",
            section = SettingsSection.SOURCES,
            titleRes = R.string.ext_installer_pref,
            categoryRes = R.string.settings_extensions,
        )

    val hideNotificationContent =
        SettingsItem(
            key = PreferenceKeys.HIDE_NOTIFICATION_CONTENT,
            section = SettingsSection.SECURITY,
            titleRes = R.string.hide_notification_content,
            summaryRes = R.string.hide_notification_content_summary,
            categoryRes = R.string.notifications,
        )

    // Search opens the Advanced page for it; that page does not highlight rows.
    val importLegacy =
        SettingsItem(
            key = "import_legacy_database",
            section = SettingsSection.ADVANCED,
            titleRes = R.string.settings_import_legacy,
            summaryRes = R.string.settings_import_legacy_summary,
        )

    /** The rows the page folds away under one header; a change to any of them marks the header. */
    internal val advancedAppearance: List<SettingsItem> =
        listOf(contrast, paletteStyle, colorSpec, corners, density, largeToolbar, settingsIcons)

    private val appearanceItems: List<SettingsItem> =
        listOf(
            colorTheme,
            nightMode,
            amoled,
            font,
            displayScale,
            animationSpeed,
            reduceMotion,
            startingTab,
            backToStart,
            navLabels,
            floatingNavBar,
            hideBottomNav,
            sideNavMode,
            sideNavExpanded,
            sideNavIconAlignment,
            seriesShortcuts,
            sourcesShortcuts,
            chapterShortcuts,
            appLanguage,
            dateFormat,
        ) + advancedAppearance

    private val libraryItems: List<SettingsItem>
        get() =
            listOf(
                editCategories,
                includeSubcategories,
                defaultCategory,
                searchInAllCategories,
                emptyCategoriesInFilter,
                dynamicCollapsedAtBottom,
                removeArticles,
                searchSuggestions,
                displayOptions,
                findDuplicates,
                chapterNames,
                autoReread,
                smartScanlatorMerge,
                markDuplicateRead,
                updateInterval,
                updateDeviceRestrictions,
                updateEntryRestrictions,
                updateCategories,
                refreshCovers,
                webhook,
                webhookUrl,
                mangaDetailsTheme,
                descriptionImages,
                chapterMissingWarnings,
                SettingsBrowseItems.showMangaSuggestions,
                SettingsBrowseItems.mangaSuggestionsSource,
                SettingsBrowseItems.precacheCoverChoices,
                SettingsBrowseItems.showRelatedManga,
            )

    private val sourceItems: List<SettingsItem>
        get() =
            with(SettingsBrowseItems) {
                listOf(
                    checkExtensionUpdates,
                    extensionRepos,
                    autoUpdateExtensions,
                    extensionInstaller,
                    revokeTrust,
                    showNsfw,
                    hideInLibrary,
                    showDuplicates,
                    onlySearchPinned,
                    sourceCategories,
                    globalSearchSourceCategory,
                    showSearchHistory,
                    clearSearchHistory,
                    sourceMigration,
                    skipPreMigration,
                    matchPinnedSources,
                    matchEnabledSources,
                )
            }

    private val securityItems: List<SettingsItem>
        get() =
            listOf(
                SettingsSecurityItems.useBiometrics,
                SettingsSecurityItems.lockAfter,
                SettingsSecurityItems.secureScreen,
                manageNotifications,
                hideNotificationContent,
            )

    val all: List<SettingsItem> =
        appearanceItems + libraryItems + SettingsRecentsItems.all + SettingsReaderItems.all +
            SettingsNovelItems.all + sourceItems + SettingsDownloadItems.all + SettingsBackupItems.all +
            SettingsStorageItems.all +
            securityItems +
            importLegacy +
            SettingsAdvancedItems.all + SettingsAppUpdateItems.all

    /** Rows that run an action instead of holding a value, so they have no default to restore. */
    val actionKeys: Set<String> =
        setOf(
            manageNotifications.key,
            editCategories.key,
            displayOptions.key,
            findDuplicates.key,
            importLegacy.key,
            SettingsBrowseItems.extensionRepos.key,
            SettingsBrowseItems.revokeTrust.key,
            SettingsBrowseItems.clearSearchHistory.key,
            SettingsBrowseItems.sourceCategories.key,
            SettingsBrowseItems.globalSearchSourceCategory.key,
            SettingsBrowseItems.sourceMigration.key,
            SettingsBrowseItems.matchPinnedSources.key,
            SettingsBrowseItems.matchEnabledSources.key,
            SettingsReaderItems.lut.key,
        ) + SettingsRecentsItems.actionKeys + SettingsNovelItems.actionKeys + SettingsBackupItems.actionKeys +
            SettingsStorageItems.actionKeys +
            SettingsAdvancedItems.actionKeys

    private fun appearance(
        key: String,
        @StringRes titleRes: Int,
        @StringRes categoryRes: Int,
        @StringRes summaryRes: Int? = null,
    ) = SettingsItem(
        key = key,
        section = SettingsSection.APPEARANCE,
        titleRes = titleRes,
        summaryRes = summaryRes,
        categoryRes = categoryRes,
    )

    private fun theme(
        key: String,
        @StringRes titleRes: Int,
    ) = appearance(key = key, titleRes = titleRes, categoryRes = R.string.app_theme)

    private fun sizeAndMotion(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
    ) = appearance(key = key, titleRes = titleRes, categoryRes = R.string.size_and_motion, summaryRes = summaryRes)

    private fun navigation(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
    ) = appearance(key = key, titleRes = titleRes, categoryRes = R.string.navigation, summaryRes = summaryRes)

    private fun shortcut(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
    ) = appearance(key = key, titleRes = titleRes, categoryRes = R.string.app_shortcuts, summaryRes = summaryRes)

    private fun locale(
        key: String,
        @StringRes titleRes: Int,
    ) = appearance(key = key, titleRes = titleRes, categoryRes = R.string.language_and_date)

    private fun advancedLook(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
    ) = appearance(key = key, titleRes = titleRes, categoryRes = R.string.advanced_appearance, summaryRes = summaryRes)

    private fun details(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
    ) = library(key = key, titleRes = titleRes, summaryRes = summaryRes, categoryRes = R.string.details_page)

    private fun library(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
        @StringRes categoryRes: Int? = null,
    ) = SettingsItem(
        key = key,
        section = SettingsSection.LIBRARY,
        titleRes = titleRes,
        summaryRes = summaryRes,
        categoryRes = categoryRes,
    )
}
