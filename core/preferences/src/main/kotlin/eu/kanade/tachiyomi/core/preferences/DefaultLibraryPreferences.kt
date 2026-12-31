package eu.kanade.tachiyomi.core.preferences

@Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.
internal class DefaultLibraryPreferences(
    private val store: PreferenceStore,
) : LibraryPreferences {
    override fun autoSyncProgressFromTrackers(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.AUTO_SYNC_PROGRESS_FROM_TRACKERS,
            true,
        )

    override fun autoUpdateTrack(): Preference<Boolean> = store.getBoolean(PreferenceKeys.AUTO_UPDATE_TRACK, true)

    override fun trackMarkedAsRead(): Preference<Boolean> = store.getBoolean(PreferenceKeys.TRACK_MARKED_AS_READ, false)

    override fun trackingsToAddOnline(): Preference<Set<String>> =
        store.getStringSet(
            PreferenceKeys.TRACKINGS_TO_ADD_ONLINE,
            emptySet(),
        )

    override fun lastUsedCatalogueSource(): Preference<Long> =
        store.getLong(
            PreferenceKeys.LAST_USED_CATALOGUE_SOURCE,
            -1L,
        )

    override fun lastUsedCategory(): Preference<Int> = store.getInt(PreferenceKeys.LAST_USED_CATEGORY, 0)

    override fun lastUsedCategoryAtTop(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.LAST_USED_CATEGORY_AT_TOP,
            true,
        )

    override fun lastUsedSources(): Preference<Set<String>> = store.getStringSet("last_used_sources", emptySet())

    override fun lastVersionCode(): Preference<Int> = store.getInt("last_version_code", 0)

    override fun librarySearchSuggestion(): Preference<String> =
        store.getString(
            key = PreferenceKeys.LIBRARY_SEARCH_SUGGESTION,
            defaultValue = "",
        )

    override fun showLibrarySearchSuggestions(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.SHOW_LIBRARY_SEARCH_SUGGESTIONS,
            false,
        )

    override fun lastLibrarySuggestion(): Preference<Long> = store.getLong("last_library_suggestion", 0L)

    override fun libraryUpdateLastTimestamp(): Preference<Long> = store.getLong("library_update_last_timestamp", 0L)

    override fun libraryUpdateDeviceRestriction(): Preference<Set<String>> =
        store.getStringSet(
            "library_update_restriction",
            setOf(DEVICE_ONLY_ON_WIFI),
        )

    override fun libraryUpdateMangaRestriction(): Preference<Set<String>> =
        store.getStringSet(
            "library_update_manga_restriction",
            setOf(MANGA_HAS_UNREAD, MANGA_NON_COMPLETED, MANGA_NON_READ),
        )

    override fun markDuplicateReadChapterAsRead(): Preference<Set<String>> =
        store.getStringSet(
            "mark_duplicate_read_chapter_read",
            emptySet(),
        )

    override fun libraryUpdateCategories(): Preference<Set<String>> =
        store.getStringSet(
            "library_update_categories",
            emptySet(),
        )

    override fun libraryUpdateCategoriesExclude(): Preference<Set<String>> =
        store.getStringSet(
            "library_update_categories_exclude",
            emptySet(),
        )

    override fun libraryLayout(): Preference<Int> = store.getInt(PreferenceKeys.LIBRARY_LAYOUT, 2)

    override fun gridSize(): Preference<Float> = store.getFloat(PreferenceKeys.GRID_SIZE, PreferenceNumbers.GRID_SIZE)

    override fun uniformGrid(): Preference<Boolean> = store.getBoolean(PreferenceKeys.UNIFORM_GRID, true)

    override fun outlineOnCovers(): Preference<Boolean> = store.getBoolean(PreferenceKeys.OUTLINE_ON_COVERS, true)

    override fun includeSubcategoryManga(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.INCLUDE_SUBCATEGORY_MANGA,
            false,
        )

    override fun compactGridAuthors(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.COMPACT_GRID_AUTHORS,
            false,
        )

    override fun downloadBadge(): Preference<Boolean> = store.getBoolean(PreferenceKeys.DOWNLOAD_BADGE, false)

    override fun languageBadge(): Preference<Boolean> = store.getBoolean(PreferenceKeys.LANGUAGE_BADGE, false)

    override fun sourceBadge(): Preference<Boolean> = store.getBoolean("display_source_badge", false)

    override fun filterDownloaded(): Preference<Int> = store.getInt(PreferenceKeys.FILTER_DOWNLOADED, 0)

    override fun filterUnread(): Preference<Int> = store.getInt(PreferenceKeys.FILTER_UNREAD, 0)

    override fun filterCompleted(): Preference<Int> = store.getInt(PreferenceKeys.FILTER_COMPLETED, 0)

    override fun filterBookmarked(): Preference<Int> = store.getInt("pref_filter_bookmarked_key", 0)

    override fun filterTracked(): Preference<Int> = store.getInt(PreferenceKeys.FILTER_TRACKED, 0)

    override fun filterMangaType(): Preference<Int> = store.getInt(PreferenceKeys.FILTER_MANGA_TYPE, 0)

    override fun showEmptyCategoriesWhileFiltering(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.SHOW_EMPTY_CATEGORIES_FILTERING,
            false,
        )

    override fun librarySortingMode(): Preference<Int> = store.getInt("library_sorting_mode", 0)

    override fun librarySortingAscending(): Preference<Boolean> = store.getBoolean("library_sorting_ascending", true)

    override fun collapsedCategories(): Preference<Set<String>> = store.getStringSet("collapsed_categories", emptySet())

    override fun collapsedDynamicCategories(): Preference<Set<String>> =
        store.getStringSet(
            "collapsed_dynamic_categories",
            emptySet(),
        )

    override fun collapsedDynamicAtBottom(): Preference<Boolean> =
        store.getBoolean(
            "collapsed_dynamic_at_bottom",
            false,
        )

    override fun hiddenSources(): Preference<Set<String>> = store.getStringSet("hidden_catalogues", emptySet())

    override fun pinnedCatalogues(): Preference<Set<String>> = store.getStringSet("pinned_catalogues", emptySet())

    override fun defaultCategory(): Preference<Int> =
        store.getInt(
            PreferenceKeys.DEFAULT_CATEGORY,
            PreferenceNumbers.DEFAULT_CATEGORY,
        )

    override fun skipRead(): Preference<Boolean> = store.getBoolean(PreferenceKeys.SKIP_READ, false)

    override fun skipFiltered(): Preference<Boolean> = store.getBoolean(PreferenceKeys.SKIP_FILTERED, true)

    override fun skipDupe(): Preference<Boolean> = store.getBoolean("skip_dupe", false)

    override fun smartScanlatorMerge(): Preference<Boolean> = store.getBoolean("smart_scanlator_merge", true)

    override fun autoReread(): Preference<Int> = store.getInt("auto_reread", 0)

    override fun unreadBadgeType(): Preference<Int> = store.getInt("unread_badge_type", 2)

    override fun categoryNumberOfItems(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.CATEGORY_NUMBER_OF_ITEMS,
            false,
        )

    override fun filterMediaKind(): Preference<Int> = store.getInt("pref_filter_library_media_kind_key", 0)

    override fun libraryCategoryJump(): Preference<Int> = store.getInt("library_category_jump", 0)

    override fun collapsedCategoriesAsRow(): Preference<Boolean> =
        store.getBoolean("library_collapsed_categories_as_row", true)

    override fun layoutPerCategory(): Preference<Boolean> = store.getBoolean("library_layout_per_category", false)

    override fun categoryLayouts(): Preference<String> =
        store.getString(key = "library_category_layouts", defaultValue = "")

    override fun hiddenLibraryCategories(): Preference<Set<String>> =
        store.getStringSet("hidden_library_categories", emptySet())

    override fun libraryOpeningCategory(): Preference<Int> = store.getInt("library_opening_category", 0)

    override fun hideCategoryUpdateButton(): Preference<Boolean> = store.getBoolean("hide_category_update_button", true)

    override fun hideStartReadingButton(): Preference<Boolean> = store.getBoolean("hide_reading_button", false)

    override fun alwaysShowChapterTransition(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.ALWAYS_SHOW_CHAPTER_TRANSITION,
            true,
        )

    override fun deleteRemovedChapters(): Preference<Int> = store.getInt(PreferenceKeys.DELETE_REMOVED_CHAPTERS, 0)

    override fun removeBookmarkedChapters(): Preference<Boolean> = store.getBoolean("pref_remove_bookmarked", false)

    override fun removeExcludeCategories(): Preference<Set<String>> =
        store.getStringSet(
            "remove_exclude_categories",
            emptySet(),
        )

    override fun filterChapterByRead(): Preference<Int> = store.getInt(PreferenceKeys.DEFAULT_CHAPTER_FILTER_BY_READ, 0)

    override fun filterChapterByDownloaded(): Preference<Int> =
        store.getInt(
            PreferenceKeys.DEFAULT_CHAPTER_FILTER_BY_DOWNLOADED,
            0,
        )

    override fun filterChapterByBookmarked(): Preference<Int> =
        store.getInt(
            PreferenceKeys.DEFAULT_CHAPTER_FILTER_BY_BOOKMARKED,
            0,
        )

    override fun sortChapterOrder(): Preference<Int> =
        store.getInt(
            PreferenceKeys.DEFAULT_CHAPTER_SORT_BY_SOURCE_OR_NUMBER,
            0,
        )

    override fun hideChapterTitlesByDefault(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.HIDE_CHAPTER_TITLES,
            false,
        )

    override fun chapterNameFormat(): Preference<Int> = store.getInt("chapter_name_format", 0)

    override fun chaptersDescAsDefault(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.CHAPTERS_DESC_AS_DEFAULT,
            true,
        )

    override fun sortChapterByAscendingOrDescending(): Preference<Int> =
        store.getInt(
            PreferenceKeys.DEFAULT_CHAPTER_SORT_BY_ASCENDING_OR_DESCENDING,
            0,
        )

    override fun coverRatios(): Preference<Set<String>> = store.getStringSet(PreferenceKeys.COVER_RATIOS, emptySet())

    override fun coverColors(): Preference<Set<String>> = store.getStringSet(PreferenceKeys.COVER_COLORS, emptySet())
}
