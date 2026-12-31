@file:Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.

package eu.kanade.tachiyomi.core.preferences

@Suppress("ComplexInterface") // J2K groups these preference accessors in one interface.
interface LibraryPreferences {
    fun autoSyncProgressFromTrackers(): Preference<Boolean>

    fun autoUpdateTrack(): Preference<Boolean>

    fun trackMarkedAsRead(): Preference<Boolean>

    fun trackingsToAddOnline(): Preference<Set<String>>

    fun lastUsedCatalogueSource(): Preference<Long>

    fun lastUsedCategory(): Preference<Int>

    fun lastUsedCategoryAtTop(): Preference<Boolean>

    fun lastUsedSources(): Preference<Set<String>>

    fun lastVersionCode(): Preference<Int>

    fun librarySearchSuggestion(): Preference<String>

    fun showLibrarySearchSuggestions(): Preference<Boolean>

    fun lastLibrarySuggestion(): Preference<Long>

    fun libraryUpdateLastTimestamp(): Preference<Long>

    fun libraryUpdateDeviceRestriction(): Preference<Set<String>>

    fun libraryUpdateMangaRestriction(): Preference<Set<String>>

    fun markDuplicateReadChapterAsRead(): Preference<Set<String>>

    fun libraryUpdateCategories(): Preference<Set<String>>

    fun libraryUpdateCategoriesExclude(): Preference<Set<String>>

    fun libraryLayout(): Preference<Int>

    fun gridSize(): Preference<Float>

    fun uniformGrid(): Preference<Boolean>

    fun outlineOnCovers(): Preference<Boolean>

    fun includeSubcategoryManga(): Preference<Boolean>

    fun compactGridAuthors(): Preference<Boolean>

    fun downloadBadge(): Preference<Boolean>

    fun languageBadge(): Preference<Boolean>

    fun sourceBadge(): Preference<Boolean>

    fun filterDownloaded(): Preference<Int>

    fun filterUnread(): Preference<Int>

    fun filterCompleted(): Preference<Int>

    fun filterBookmarked(): Preference<Int>

    fun filterTracked(): Preference<Int>

    fun filterMangaType(): Preference<Int>

    @Suppress("FunctionNameMaxLength") // J2K preference accessor name is part of the parity contract.
    fun showEmptyCategoriesWhileFiltering(): Preference<Boolean>

    fun librarySortingMode(): Preference<Int>

    fun librarySortingAscending(): Preference<Boolean>

    fun collapsedCategories(): Preference<Set<String>>

    fun collapsedDynamicCategories(): Preference<Set<String>>

    fun collapsedDynamicAtBottom(): Preference<Boolean>

    fun hiddenSources(): Preference<Set<String>>

    fun pinnedCatalogues(): Preference<Set<String>>

    fun defaultCategory(): Preference<Int>

    fun skipRead(): Preference<Boolean>

    fun skipFiltered(): Preference<Boolean>

    fun skipDupe(): Preference<Boolean>

    fun smartScanlatorMerge(): Preference<Boolean>

    fun autoReread(): Preference<Int>

    fun unreadBadgeType(): Preference<Int>

    fun categoryNumberOfItems(): Preference<Boolean>

    fun hideStartReadingButton(): Preference<Boolean>

    /** Tachi only: each category keeps its own layout. Off by default. */
    fun layoutPerCategory(): Preference<Boolean>

    /** 0 shows manga and novels, 1 the manga alone, 2 the novels alone. */
    fun filterMediaKind(): Preference<Int>

    fun libraryCategoryJump(): Preference<Int>

    fun collapsedCategoriesAsRow(): Preference<Boolean>

    /** Tachi only: the layout of each category, one `key<TAB>layout` line per category. */
    fun categoryLayouts(): Preference<String>

    /** Tachi only: the ids of the categories that the library leaves out. */
    fun hiddenLibraryCategories(): Preference<Set<String>>

    /** Tachi only: the id of the category the library opens on, 0 for the last one seen. */
    fun libraryOpeningCategory(): Preference<Int>

    /** Tachi only: hides the refresh button on each category header. On by default. */
    fun hideCategoryUpdateButton(): Preference<Boolean>

    fun alwaysShowChapterTransition(): Preference<Boolean>

    fun deleteRemovedChapters(): Preference<Int>

    fun removeBookmarkedChapters(): Preference<Boolean>

    fun removeExcludeCategories(): Preference<Set<String>>

    fun filterChapterByRead(): Preference<Int>

    fun filterChapterByDownloaded(): Preference<Int>

    fun filterChapterByBookmarked(): Preference<Int>

    fun sortChapterOrder(): Preference<Int>

    fun hideChapterTitlesByDefault(): Preference<Boolean>

    fun chapterNameFormat(): Preference<Int>

    fun chaptersDescAsDefault(): Preference<Boolean>

    @Suppress("FunctionNameMaxLength") // J2K preference accessor name is part of the parity contract.
    fun sortChapterByAscendingOrDescending(): Preference<Int>

    fun coverRatios(): Preference<Set<String>>

    fun coverColors(): Preference<Set<String>>
}
