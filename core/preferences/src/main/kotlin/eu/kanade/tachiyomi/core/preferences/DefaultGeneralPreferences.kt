package eu.kanade.tachiyomi.core.preferences

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale

private const val FULL_PERCENT = 100
private const val READ_BUTTON_END = 2

@Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.
internal class DefaultGeneralPreferences(
    private val store: PreferenceStore,
) : GeneralPreferences {
    override fun startingTab(): Preference<Int> = store.getInt(PreferenceKeys.STARTING_TAB, 0)

    override fun backReturnsToStart(): Preference<Boolean> = store.getBoolean(PreferenceKeys.BACK_TO_START, true)

    override fun hasShownNotifPermission(): Preference<Boolean> =
        store.getBoolean(
            "has_shown_notification_permission",
            false,
        )

    override fun hasDeniedA11FilePermission(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.DENIED_A11_FILE_PERMISSION,
            false,
        )

    override fun dateFormatPreference(): Preference<String> =
        store.getString(
            key = PreferenceKeys.DATE_FORMAT,
            defaultValue = "",
        )

    override fun dateFormat(format: String): DateFormat =
        if (format.isEmpty()) {
            DateFormat.getDateInstance(DateFormat.SHORT)
        } else {
            SimpleDateFormat(format, Locale.getDefault())
        }

    override fun appLanguage(): Preference<String> =
        store.getString(key = PreferenceKeys.APP_LANGUAGE, defaultValue = "")

    override fun useBiometrics(): Preference<Boolean> = store.getBoolean(PreferenceKeys.USE_BIOMETRICS, false)

    override fun lockAfter(): Preference<Int> = store.getInt(PreferenceKeys.LOCK_AFTER, 0)

    override fun lastUnlock(): Preference<Long> = store.getLong(PreferenceKeys.LAST_UNLOCK, 0L)

    override fun secureScreen(): Preference<PreferenceValues.SecureScreenMode> =
        store.getEnum(
            "secure_screen_v2",
            PreferenceValues.SecureScreenMode.INCOGNITO,
        )

    override fun hideNotificationContent(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.HIDE_NOTIFICATION_CONTENT,
            false,
        )

    override fun removeArticles(): Preference<Boolean> = store.getBoolean(PreferenceKeys.REMOVE_ARTICLES, false)

    override fun showAllCategories(): Preference<Boolean> = store.getBoolean("show_all_categories", true)

    override fun showAllCategoriesWhenSearchingSingleCategory(): Preference<Boolean> =
        store.getBoolean(
            "show_all_categories_when_searching_single_category",
            false,
        )

    override fun hopperGravity(): Preference<Int> = store.getInt("hopper_gravity", 1)

    override fun filterOrder(): Preference<String> = store.getString(key = "filter_order", defaultValue = "urdcmbt")

    override fun hopperLongPressAction(): Preference<Int> = store.getInt(PreferenceKeys.HOPPER_LONG_PRESS, 0)

    override fun hideHopper(): Preference<Boolean> = store.getBoolean("hide_hopper", false)

    override fun autohideHopper(): Preference<Boolean> = store.getBoolean(PreferenceKeys.AUTO_HIDE_HOPPER, true)

    override fun groupLibraryBy(): Preference<Int> = store.getInt("group_library_by", 0)

    override fun showCategoryInTitle(): Preference<Boolean> = store.getBoolean("category_in_title", false)

    override fun onlySearchPinned(): Preference<Boolean> = store.getBoolean(PreferenceKeys.ONLY_SEARCH_PINNED, false)

    override fun onlySearchWithResults(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.ONLY_SEARCH_WITH_RESULTS,
            false,
        )

    override fun hideInLibraryItems(): Preference<Boolean> = store.getBoolean("browse_hide_in_library_items", false)

    override fun showDuplicateInLibraryItems(): Preference<Boolean> =
        store.getBoolean(
            "browse_show_duplicate_in_library_items",
            false,
        )

    override fun shownFilterTutorial(): Preference<Boolean> = store.getBoolean("shown_filter_tutorial", false)

    override fun shownChapterSwipeTutorial(): Preference<Boolean> = store.getBoolean("shown_swipe_tutorial", false)

    override fun shownDownloadQueueTutorial(): Preference<Boolean> = store.getBoolean("shown_download_queue", false)

    override fun shownLongPressCategoryTutorial(): Preference<Boolean> =
        store.getBoolean(
            "shown_long_press_category",
            false,
        )

    override fun shownHopperSwipeTutorial(): Preference<Boolean> = store.getBoolean("shown_hopper_swipe", false)

    override fun shownDownloadSwipeTutorial(): Preference<Boolean> = store.getBoolean("shown_download_tutorial", false)

    override fun hideBottomNavOnScroll(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.HIDE_BOTTOM_NAV_ON_SCROLL,
            true,
        )

    override fun sideNavIconAlignment(): Preference<Int> = store.getInt(PreferenceKeys.SIDE_NAV_ICON_ALIGNMENT, 1)

    override fun sideNavExpanded(): Preference<Boolean> = store.getBoolean(PreferenceKeys.SIDE_NAV_EXPANDED, true)

    override fun showNsfwSources(): Preference<Boolean> = store.getBoolean(PreferenceKeys.SHOW_NSFW_SOURCE, true)

    override fun themeMangaDetails(): Preference<Boolean> = store.getBoolean(PreferenceKeys.THEME_MANGA_DETAILS, true)

    override fun renderDescriptionImages(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.RENDER_DESCRIPTION_IMAGES,
            true,
        )

    override fun showChapterMissingWarnings(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.SHOW_CHAPTER_MISSING_WARNINGS,
            true,
        )

    override fun useLargeToolbar(): Preference<Boolean> = store.getBoolean("use_large_toolbar", true)

    override fun mangaSuggestions(): Preference<Int> = store.getInt("manga_suggestions", 1)

    override fun uiDensity(): Preference<Int> = store.getInt("ui_density", 1)

    override fun cornerStyle(): Preference<Int> = store.getInt("ui_corner_style", 0)

    override fun colorContrast(): Preference<Int> = store.getInt("ui_color_contrast", 0)

    override fun appFont(): Preference<Int> = store.getInt("ui_app_font", 0)

    override fun reduceMotion(): Preference<Boolean> = store.getBoolean("ui_reduce_motion", false)

    override fun animationSpeed(): Preference<Int> = store.getInt("ui_animation_speed", FULL_PERCENT)

    override fun displayScale(): Preference<Int> = store.getInt(DISPLAY_SCALE_KEY, FULL_PERCENT)

    override fun floatingNavBar(): Preference<Boolean> = store.getBoolean("ui_floating_nav_bar", false)

    override fun paletteStyle(): Preference<Int> = store.getInt("ui_palette_style", 0)

    override fun colorSpec(): Preference<Int> = store.getInt("ui_color_spec", 0)

    override fun settingsIcons(): Preference<Boolean> = store.getBoolean("ui_settings_icons", true)

    override fun navLabels(): Preference<Int> = store.getInt("ui_nav_labels", 0)

    override fun mangaSuggestionsSource(): Preference<Int> = store.getInt("manga_suggestions_source", 0)

    override fun mangaRelations(): Preference<Boolean> = store.getBoolean("manga_relations", true)

    override fun precacheCoverChoices(): Preference<Int> = store.getInt("precache_cover_choices", 1)

    override fun showHiddenChapters(): Preference<Boolean> = store.getBoolean("show_hidden_chapters", false)

    override fun readButtonSide(): Preference<Int> = store.getInt("ui_read_button_side", READ_BUTTON_END)

    override fun webhookEnabled(): Preference<Boolean> = store.getBoolean("webhook_enabled", false)

    override fun webhookUrl(): Preference<String> =
        store.getString(
            key = Preference.privateKey("webhook_url"),
            defaultValue = "",
        )

    override fun showSeriesInShortcuts(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.SHOW_SERIES_IN_SHORTCUTS,
            true,
        )

    override fun showSourcesInShortcuts(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.SHOW_SOURCES_IN_SHORTCUTS,
            true,
        )

    override fun openChapterInShortcuts(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.OPEN_CHAPTER_IN_SHORTCUTS,
            true,
        )

    override fun incognitoMode(): Preference<Boolean> = store.getBoolean(PreferenceKeys.INCOGNITO_MODE, false)

    override fun incognitoExtensions(): Preference<Set<String>> =
        store.getStringSet(
            PreferenceKeys.INCOGNITO_EXTENSIONS,
            emptySet(),
        )

    override fun hasPromptedBeforeUpdateAll(): Preference<Boolean> = store.getBoolean("has_prompted_update_all", false)

    override fun sideNavMode(): Preference<Int> = store.getInt(PreferenceKeys.SIDE_NAV_MODE, 0)

    override fun useStaggeredGrid(): Preference<Boolean> = store.getBoolean("use_staggered_grid", false)
}
