package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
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

    val extensionInstaller =
        SettingsItem(
            key = "extension_installer",
            section = SettingsSection.BROWSE,
            titleRes = R.string.ext_installer_pref,
            categoryRes = R.string.settings_extensions,
        )

    // Search opens the Advanced page for it; that page does not highlight rows.
    val importLegacy =
        SettingsItem(
            key = "import_legacy_database",
            section = SettingsSection.ADVANCED,
            titleRes = R.string.settings_import_legacy,
            summaryRes = R.string.settings_import_legacy_summary,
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
            corners,
            font,
            largeToolbar,
            density,
            reduceMotion,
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
            extensionInstaller,
            importLegacy,
        )

    /** Rows that run an action instead of holding a value, so they have no default to restore. */
    val actionKeys: Set<String> = setOf(manageNotifications.key, importLegacy.key)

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
}
