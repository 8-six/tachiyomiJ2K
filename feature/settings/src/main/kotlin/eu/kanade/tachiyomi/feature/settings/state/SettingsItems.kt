package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.core.designsystem.R as DesignSystemR

/** Every row of the settings pages this module draws, in page order. Search indexes them from here. */
object SettingsItems {
    val startingTab = general(PreferenceKeys.STARTING_TAB, R.string.starting_screen)

    val backToStart =
        general(
            key = PreferenceKeys.BACK_TO_START,
            titleRes = R.string.back_to_start,
            summaryRes = R.string.pressing_back_to_start,
        )

    // An action, not a preference: it opens the system notification settings of the app.
    val manageNotifications = general("pref_manage_notifications", R.string.pref_manage_notifications)

    val seriesShortcuts =
        general(
            key = PreferenceKeys.SHOW_SERIES_IN_SHORTCUTS,
            titleRes = R.string.show_recent_series,
            summaryRes = R.string.includes_recently_read_updated_added,
            categoryRes = R.string.app_shortcuts,
        )

    val sourcesShortcuts =
        general(
            key = PreferenceKeys.SHOW_SOURCES_IN_SHORTCUTS,
            titleRes = R.string.show_recent_sources,
            categoryRes = R.string.app_shortcuts,
        )

    val chapterShortcuts =
        general(
            key = PreferenceKeys.OPEN_CHAPTER_IN_SHORTCUTS,
            titleRes = R.string.series_opens_new_chapters,
            summaryRes = R.string.no_new_chapters_open_details,
            categoryRes = R.string.app_shortcuts,
        )

    val dateFormat = general(PreferenceKeys.DATE_FORMAT, R.string.date_format, categoryRes = R.string.locale)

    val appLanguage = general(PreferenceKeys.APP_LANGUAGE, R.string.language, categoryRes = R.string.locale)

    val lightTheme = theme(PreferenceKeys.LIGHT_THEME, DesignSystemR.string.light_theme)

    val darkTheme = theme(PreferenceKeys.DARK_THEME, DesignSystemR.string.dark_theme)

    val followSystemTheme = theme(PreferenceKeys.NIGHT_MODE, DesignSystemR.string.follow_system_theme)

    val amoled = theme(PreferenceKeys.THEME_DARK_AMOLED, R.string.pure_black_dark_mode)

    val contrast = theme("ui_color_contrast", DesignSystemR.string.color_contrast)

    val paletteStyle = theme(key = "ui_palette_style", titleRes = R.string.palette_style)

    val colorSpec = theme(key = "ui_color_spec", titleRes = R.string.color_spec)

    val corners = style("ui_corner_style", DesignSystemR.string.corner_style)

    val font =
        style(
            key = "ui_app_font",
            titleRes = DesignSystemR.string.app_font,
            summaryRes = DesignSystemR.string.app_font_summary,
        )

    val largeToolbar =
        style(
            key = "use_large_toolbar",
            titleRes = R.string.expanded_toolbar,
            summaryRes = R.string.show_larger_toolbar,
        )

    val density = style("ui_density", DesignSystemR.string.ui_density)

    val reduceMotion =
        style(
            key = "ui_reduce_motion",
            titleRes = DesignSystemR.string.reduce_motion,
            summaryRes = DesignSystemR.string.reduce_motion_summary,
        )

    val animationSpeed =
        style(
            key = "ui_animation_speed",
            titleRes = R.string.animation_speed,
            summaryRes = R.string.animation_speed_summary,
        )

    val displayScale =
        style(
            key = "ui_display_scale",
            titleRes = R.string.display_scale,
            summaryRes = R.string.display_scale_summary,
        )

    val floatingNavBar =
        style(
            key = "ui_floating_nav_bar",
            titleRes = R.string.floating_nav_bar,
            summaryRes = R.string.floating_nav_bar_summary,
        )

    val settingsIcons =
        style(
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

    val novelsTab =
        navigation(
            key = "novels_tab",
            titleRes = R.string.novels_tab,
            summaryRes = R.string.novels_tab_summary,
        )

    val sideNavIconAlignment = navigation(PreferenceKeys.SIDE_NAV_ICON_ALIGNMENT, R.string.side_nav_icon_alignment)

    val sideNavMode =
        navigation(
            key = PreferenceKeys.SIDE_NAV_MODE,
            titleRes = R.string.use_side_navigation,
            summaryRes = R.string.by_default_side_nav_info,
        )

    val sideNavExpanded = navigation(PreferenceKeys.SIDE_NAV_EXPANDED, R.string.expand_side_navigation)

    val removeArticles =
        library(
            key = PreferenceKeys.REMOVE_ARTICLES,
            titleRes = R.string.sort_by_ignoring_articles,
            summaryRes = R.string.when_sorting_ignore_articles,
            categoryRes = R.string.settings_general,
        )

    val chapterNames = library("chapter_name_format", R.string.chapter_names, categoryRes = R.string.settings_general)

    val autoReread =
        library(
            key = "auto_reread",
            titleRes = R.string.auto_reread,
            summaryRes = R.string.auto_reread_summary,
            categoryRes = R.string.settings_general,
        )

    val smartScanlatorMerge =
        library(
            key = "smart_scanlator_merge",
            titleRes = R.string.smart_scanlator_merge,
            summaryRes = R.string.smart_scanlator_merge_summary,
            categoryRes = R.string.settings_general,
        )

    val searchSuggestions =
        library(
            key = PreferenceKeys.SHOW_LIBRARY_SEARCH_SUGGESTIONS,
            titleRes = R.string.search_suggestions,
            summaryRes = R.string.search_tips_show_periodically,
            categoryRes = R.string.settings_general,
        )

    val markDuplicateRead =
        library(
            key = "mark_duplicate_read_chapter_read",
            titleRes = R.string.pref_mark_duplicate_read_chapter_read,
            categoryRes = R.string.settings_general,
        )

    // An action, not a preference: it opens the duplicates page, under J2K's key.
    val findDuplicates =
        library(
            key = "find_duplicates",
            titleRes = R.string.find_duplicates,
            summaryRes = R.string.find_duplicates_summary,
            categoryRes = R.string.settings_general,
        )

    // An action, not a preference: it opens Edit categories.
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
            section = SettingsSection.BROWSE,
            titleRes = R.string.ext_installer_pref,
            categoryRes = R.string.settings_extensions,
        )

    val hideNotificationContent =
        SettingsItem(
            key = PreferenceKeys.HIDE_NOTIFICATION_CONTENT,
            section = SettingsSection.SECURITY,
            titleRes = R.string.hide_notification_content,
            summaryRes = R.string.hide_notification_content_summary,
        )

    // Search opens the Advanced page for it; that page does not highlight rows.
    val importLegacy =
        SettingsItem(
            key = "import_legacy_database",
            section = SettingsSection.ADVANCED,
            titleRes = R.string.settings_import_legacy,
            summaryRes = R.string.settings_import_legacy_summary,
        )

    // J2K's Browse order: library, extensions with installer, global search, suggestions, history, migration, NSFW.
    private val browseItems: List<SettingsItem>
        get() =
            with(SettingsBrowseItems) {
                listOf(
                    hideInLibrary,
                    showDuplicates,
                    checkExtensionUpdates,
                    extensionRepos,
                    autoUpdateExtensions,
                    extensionInstaller,
                    revokeTrust,
                    onlySearchPinned,
                    showMangaSuggestions,
                    mangaSuggestionsSource,
                    precacheCoverChoices,
                    showRelatedManga,
                    showSearchHistory,
                    clearSearchHistory,
                    sourceMigration,
                    skipPreMigration,
                    matchPinnedSources,
                    matchEnabledSources,
                    showNsfw,
                )
            }

    // J2K's Security page order: the lock rows, notifications, then the secure screen.
    private val securityItems: List<SettingsItem>
        get() =
            listOf(
                SettingsSecurityItems.useBiometrics,
                SettingsSecurityItems.lockAfter,
                hideNotificationContent,
                SettingsSecurityItems.secureScreen,
            )

    val all: List<SettingsItem> =
        listOf(
            startingTab,
            backToStart,
            manageNotifications,
            seriesShortcuts,
            sourcesShortcuts,
            chapterShortcuts,
            dateFormat,
            appLanguage,
            lightTheme,
            darkTheme,
            followSystemTheme,
            amoled,
            contrast,
            paletteStyle,
            colorSpec,
            corners,
            font,
            largeToolbar,
            density,
            reduceMotion,
            animationSpeed,
            displayScale,
            floatingNavBar,
            settingsIcons,
            mangaDetailsTheme,
            descriptionImages,
            chapterMissingWarnings,
            hideBottomNav,
            navLabels,
            novelsTab,
            sideNavIconAlignment,
            sideNavMode,
            sideNavExpanded,
            removeArticles,
            chapterNames,
            autoReread,
            smartScanlatorMerge,
            searchSuggestions,
            markDuplicateRead,
            editCategories,
            includeSubcategories,
            defaultCategory,
            updateInterval,
            updateDeviceRestrictions,
            updateEntryRestrictions,
            updateCategories,
            refreshCovers,
            webhook,
            webhookUrl,
            findDuplicates,
        ) + SettingsAppUpdateItems.all + SettingsReaderItems.all + SettingsNovelItems.all + SettingsDownloadItems.all +
            browseItems +
            securityItems + SettingsBackupItems.all + importLegacy + SettingsAdvancedItems.all

    /** Rows that run an action instead of holding a value, so they have no default to restore. */
    val actionKeys: Set<String> =
        setOf(
            manageNotifications.key,
            editCategories.key,
            findDuplicates.key,
            importLegacy.key,
            SettingsDownloadItems.location.key,
            SettingsDownloadItems.storageUsage.key,
            SettingsBrowseItems.extensionRepos.key,
            SettingsBrowseItems.revokeTrust.key,
            SettingsBrowseItems.clearSearchHistory.key,
            SettingsBrowseItems.sourceMigration.key,
            SettingsBrowseItems.matchPinnedSources.key,
            SettingsBrowseItems.matchEnabledSources.key,
            SettingsReaderItems.lut.key,
        ) + SettingsBackupItems.actionKeys + SettingsAdvancedItems.actionKeys

    private fun general(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
        @StringRes categoryRes: Int? = null,
    ) = SettingsItem(
        key = key,
        section = SettingsSection.GENERAL,
        titleRes = titleRes,
        summaryRes = summaryRes,
        categoryRes = categoryRes,
    )

    private fun theme(
        key: String,
        @StringRes titleRes: Int,
    ) = SettingsItem(
        key = key,
        section = SettingsSection.APPEARANCE,
        titleRes = titleRes,
        categoryRes = R.string.app_theme,
    )

    private fun style(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
    ) = SettingsItem(
        key = key,
        section = SettingsSection.APPEARANCE,
        titleRes = titleRes,
        summaryRes = summaryRes,
        categoryRes = R.string.appearance_style,
    )

    private fun details(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
    ) = SettingsItem(
        key = key,
        section = SettingsSection.APPEARANCE,
        titleRes = titleRes,
        summaryRes = summaryRes,
        categoryRes = R.string.details_page,
    )

    private fun navigation(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
    ) = SettingsItem(
        key = key,
        section = SettingsSection.APPEARANCE,
        titleRes = titleRes,
        summaryRes = summaryRes,
        categoryRes = R.string.navigation,
    )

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
