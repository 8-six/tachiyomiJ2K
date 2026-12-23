package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.UnreadBadgeMode
import eu.kanade.tachiyomi.domain.library.UnreadFilter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongMethod") // Preference matrices keep related keys and asserted values together.
class LibraryPreferencesAdapterTest {
    @Test
    fun `defaults use comfortable grid category grouping and count badges`() {
        val adapter = adapter(FakePreferenceStore())

        val snapshot = adapter.read(MediaKind.MANGA)

        assertEquals(LibraryLayout.COMFORTABLE_GRID, snapshot.display.layout)
        assertEquals(1f, snapshot.display.gridSize)
        assertEquals(LibraryGrouping.CATEGORY, snapshot.grouping)
        assertEquals(LibrarySorting(), snapshot.sorting)
        assertFalse(snapshot.filter.isActive)
        assertEquals(UnreadBadgeMode.COUNT, snapshot.badgeSettings.unreadMode)
        assertNull(snapshot.searchSuggestion)
        assertTrue(snapshot.isSmartMergeEnabled)
        assertEquals(LibraryFilterItem.DEFAULT_ORDER, snapshot.filterOrder)
        assertFalse(snapshot.isFilterTutorialShown)
    }

    @Test
    fun `the first-use tips are pending until j2k's keys say they were shown`() {
        val store = FakePreferenceStore()
        val adapter = adapter(store)
        val before = adapter.read(MediaKind.MANGA).display

        adapter.setDisplay(before.copy(hopperGravity = 2, isHopperTipPending = false, isLongPressTipPending = false))
        val after = adapter.read(MediaKind.MANGA).display

        assertTrue(before.isHopperTipPending)
        assertTrue(before.isLongPressTipPending)
        assertFalse(after.isHopperTipPending)
        assertFalse(after.isLongPressTipPending)
        assertEquals(2, after.hopperGravity)
    }

    @Test
    fun `listening reloads once, then once for each change`() =
        runTest {
            val store = FakePreferenceStore()
            var reloads = 0

            backgroundScope.launch { adapter(store).changes().collect { reloads++ } }
            runCurrent()
            val atStart = reloads

            adapter(store).setFilterTutorialShown(true)
            runCurrent()

            assertEquals(1, atStart)
            assertEquals(2, reloads)
        }

    @Test
    fun `reads existing j2k keys including per kind category grouping and selection`() {
        val store = FakePreferenceStore()

        store.put("last_used_category", 3)
        store.put("novel_last_used_category", 7)
        store.put("last_used_category_at_top", false)
        store.put("novel_last_used_category_at_top", true)
        store.put("group_library_by", 2)
        store.put("novel_group_library_by", 6)
        store.put("pref_display_library_layout", 3)
        store.put("grid_size_float", 1.25f)
        store.put("uniform_grid", false)
        store.put("use_staggered_grid", true)
        store.put("outline_on_covers", false)
        store.put("compact_grid_authors", true)
        store.put("display_source_badge", true)
        store.put("display_number_of_items", true)
        store.put("show_empty_categories_filtering", true)
        store.put("show_library_search_suggestions", true)
        store.put("collapsed_dynamic_at_bottom", true)
        store.put("display_download_badge", true)
        store.put("display_language_badge", true)
        store.put("unread_badge_type", 1)
        store.put("pref_filter_unread_key", 3)
        store.put("pref_filter_downloaded_key", 2)
        store.put("pref_filter_completed_key", 1)
        store.put("pref_filter_tracked_key", 2)
        store.put("pref_filter_bookmarked_key", 1)
        store.put("pref_filter_manga_type_key", 5)
        store.put("library_sorting_mode", 3)
        store.put("library_sorting_ascending", false)
        store.put("remove_articles", true)
        store.put("smart_scanlator_merge", false)
        store.put("collapsed_categories", setOf("4", "7"))
        store.put("collapsed_dynamic_categories", setOf("2▄╪\t▄╪\t▄1"))
        store.put("cover_ratio", setOf("10|1.5"))
        store.put("cover_colors", setOf("10|-123|456"))
        store.put(key = "library_search_suggestion", value = "Blue Period")
        val adapter = adapter(store)

        val manga = adapter.read(MediaKind.MANGA)
        val novel = adapter.read(MediaKind.NOVEL)

        assertEquals(3, manga.lastUsedCategoryOrder)
        assertFalse(manga.isLastUsedCategoryAtTop)
        assertEquals(7, novel.lastUsedCategoryOrder)
        assertTrue(novel.isLastUsedCategoryAtTop)
        assertEquals(LibraryGrouping.SOURCE, manga.grouping)
        assertEquals(LibraryGrouping.AUTHOR, novel.grouping)
        assertEquals(LibraryLayout.COVER_ONLY_GRID, manga.display.layout)
        assertEquals(1.25f, manga.display.gridSize)
        assertFalse(manga.display.isUniformGrid)
        assertTrue(manga.display.isStaggeredGrid)
        assertFalse(manga.display.isOutlineOnCovers)
        assertTrue(manga.display.isCompactGridAuthors)
        assertTrue(manga.display.isSourceBadgeShown)
        assertTrue(manga.display.isCategoryItemCountShown)
        assertTrue(manga.display.isShowingEmptyCategoriesWhileFiltering)
        assertTrue(manga.display.isShowingSearchSuggestions)
        assertTrue(manga.display.isCollapsedDynamicAtBottom)
        assertEquals(
            LibraryBadgeSettings(
                unreadMode = UnreadBadgeMode.DOT,
                isDownloadBadgeShown = true,
                isLanguageBadgeShown = true,
            ),
            manga.badgeSettings,
        )
        assertEquals(
            LibraryFilter(
                unread = UnreadFilter.UNREAD_AND_UNSTARTED,
                downloaded = FilterState.EXCLUDE,
                completed = FilterState.INCLUDE,
                tracked = FilterState.EXCLUDE,
                bookmarked = FilterState.INCLUDE,
                seriesType = SeriesType.WEBTOON,
            ),
            manga.filter,
        )
        assertEquals(
            LibrarySorting(
                sort = LibrarySort.UNREAD,
                isAscending = false,
                isTitleArticlesRemoved = true,
            ),
            manga.sorting,
        )
        assertFalse(manga.isSmartMergeEnabled)
        assertEquals(setOf(4L, 7L), manga.collapsedCategoryIds)
        assertEquals(setOf("2▄╪\t▄╪\t▄1"), manga.collapsedDynamicGroups)
        assertEquals(mapOf(10L to 1.5f), manga.coverRatios)
        assertEquals(mapOf(10L to LibraryCoverColors(dominant = -123, text = 456)), manga.coverColors)
        assertEquals("Blue Period", manga.searchSuggestion)
    }

    @Test
    fun `invalid stored values fall back without throwing`() {
        val store = FakePreferenceStore()

        store.put("pref_display_library_layout", 99)
        store.put("library_sorting_mode", -4)
        store.put("group_library_by", 42)
        store.put("pref_filter_unread_key", -1)
        store.put("pref_filter_downloaded_key", 9)
        store.put("pref_filter_manga_type_key", 99)
        store.put("unread_badge_type", 88)
        store.put("collapsed_categories", setOf("not-a-number", "5"))
        store.put("cover_ratio", setOf("bad", "1|nan", "2|-1", "3|1.7"))
        store.put("cover_colors", setOf("bad", "4|not-int", "5|10|20"))
        val adapter = adapter(store)

        val snapshot = adapter.read(MediaKind.MANGA)

        assertEquals(LibraryLayout.COMFORTABLE_GRID, snapshot.display.layout)
        assertEquals(LibrarySort.TITLE, snapshot.sorting.sort)
        assertEquals(LibraryGrouping.CATEGORY, snapshot.grouping)
        assertEquals(UnreadFilter.IGNORE, snapshot.filter.unread)
        assertEquals(FilterState.IGNORE, snapshot.filter.downloaded)
        assertNull(snapshot.filter.seriesType)
        assertEquals(UnreadBadgeMode.COUNT, snapshot.badgeSettings.unreadMode)
        assertEquals(setOf(5L), snapshot.collapsedCategoryIds)
        assertEquals(mapOf(3L to 1.7f), snapshot.coverRatios)
        assertEquals(mapOf(5L to LibraryCoverColors(dominant = 10, text = 20)), snapshot.coverColors)
    }

    @Test
    fun `writes use the existing j2k keys per kind`() {
        val store = FakePreferenceStore()
        val adapter = adapter(store)

        adapter.setLastUsedCategory(MediaKind.MANGA, 2)
        adapter.setLastUsedCategory(MediaKind.NOVEL, 5)
        adapter.setLastUsedCategoryAtTop(MediaKind.MANGA, false)
        adapter.setLastUsedCategoryAtTop(MediaKind.NOVEL, true)
        adapter.setGrouping(MediaKind.MANGA, LibraryGrouping.TAG)
        adapter.setGrouping(MediaKind.NOVEL, LibraryGrouping.LANGUAGE)
        adapter.setFilter(
            LibraryFilter(
                unread = UnreadFilter.EXCLUDE,
                downloaded = FilterState.INCLUDE,
                completed = FilterState.IGNORE,
                tracked = FilterState.EXCLUDE,
                bookmarked = FilterState.IGNORE,
                seriesType = SeriesType.MANHWA,
            ),
        )
        adapter.setSorting(LibrarySorting(sort = LibrarySort.LATEST_CHAPTER, isAscending = false))
        adapter.setBadgeSettings(
            LibraryBadgeSettings(
                unreadMode = UnreadBadgeMode.DOT,
                isDownloadBadgeShown = true,
                isLanguageBadgeShown = false,
            ),
        )
        adapter.setDisplay(
            LibraryDisplaySettings(
                layout = LibraryLayout.COVER_ONLY_GRID,
                gridSize = 1.5f,
                isUniformGrid = false,
                isStaggeredGrid = true,
                isOutlineOnCovers = false,
                isCompactGridAuthors = true,
                isCategoryItemCountShown = true,
                isSourceBadgeShown = true,
                isShowingEmptyCategoriesWhileFiltering = true,
                isShowingSearchSuggestions = true,
                isCollapsedDynamicAtBottom = true,
            ),
        )
        adapter.setCollapsedCategories(setOf(4L, 8L))
        adapter.setCollapsedDynamicGroups(setOf("1▄╪\t▄╪\t▄Action"))

        assertEquals(2, store.raw()["last_used_category"])
        assertEquals(5, store.raw()["novel_last_used_category"])
        assertEquals(false, store.raw()["last_used_category_at_top"])
        assertEquals(true, store.raw()["novel_last_used_category_at_top"])
        assertEquals(1, store.raw()["group_library_by"])
        assertEquals(7, store.raw()["novel_group_library_by"])
        assertEquals(2, store.raw()["pref_filter_unread_key"])
        assertEquals(1, store.raw()["pref_filter_downloaded_key"])
        assertEquals(0, store.raw()["pref_filter_completed_key"])
        assertEquals(2, store.raw()["pref_filter_tracked_key"])
        assertEquals(0, store.raw()["pref_filter_bookmarked_key"])
        assertEquals(2, store.raw()["pref_filter_manga_type_key"])
        assertEquals(2, store.raw()["library_sorting_mode"])
        assertEquals(false, store.raw()["library_sorting_ascending"])
        assertEquals(1, store.raw()["unread_badge_type"])
        assertEquals(true, store.raw()["display_download_badge"])
        assertEquals(false, store.raw()["display_language_badge"])
        assertEquals(3, store.raw()["pref_display_library_layout"])
        assertEquals(1.5f, store.raw()["grid_size_float"])
        assertEquals(false, store.raw()["uniform_grid"])
        assertEquals(true, store.raw()["use_staggered_grid"])
        assertEquals(setOf("4", "8"), store.raw()["collapsed_categories"])
        assertEquals(setOf("1▄╪\t▄╪\t▄Action"), store.raw()["collapsed_dynamic_categories"])
    }

    @Test
    fun `sorting round-trips every criterion direction and remove articles`() {
        for (sort in LibrarySort.entries) {
            for (ascending in listOf(true, false)) {
                for (removeArticles in listOf(true, false)) {
                    val store = FakePreferenceStore()
                    val adapter = adapter(store)
                    val sorting =
                        LibrarySorting(
                            sort = sort,
                            isAscending = ascending,
                            isTitleArticlesRemoved = removeArticles,
                        )

                    adapter.setSorting(sorting)

                    assertEquals(sorting, adapter.read(MediaKind.MANGA).sorting)
                }
            }
        }

        val extraCodes =
            LibrarySort.entries.associateWith { sort ->
                val store = FakePreferenceStore()

                adapter(store).setSorting(LibrarySorting(sort = sort))

                store.raw()["library_sorting_mode"]
            }

        assertEquals(8, extraCodes.getValue(LibrarySort.RANDOM))
        assertEquals(9, extraCodes.getValue(LibrarySort.AUTHOR))
        assertEquals(10, extraCodes.getValue(LibrarySort.ARTIST))
        assertEquals(11, extraCodes.getValue(LibrarySort.SOURCE))
    }

    @Test
    fun `search suggestion persists and clears through the j2k key`() {
        val store = FakePreferenceStore()
        val adapter = adapter(store)

        adapter.setSearchSuggestion("Blue Period")

        assertEquals("Blue Period", store.raw()["library_search_suggestion"])
        assertEquals("Blue Period", adapter.read(MediaKind.MANGA).searchSuggestion)

        adapter.setSearchSuggestion(null)

        assertEquals("", store.raw()["library_search_suggestion"])
        assertNull(adapter.read(MediaKind.MANGA).searchSuggestion)
    }

    @Test
    fun `cover ratios and colors persist update remove and ignore invalid ratios`() {
        val store = FakePreferenceStore()
        val adapter = adapter(store)
        val colors = LibraryCoverColors(dominant = 10, text = 20)

        adapter.setCoverRatios(mapOf(1L to 1.5f, 2L to Float.NaN, 3L to -1f))
        adapter.setCoverColors(mapOf(1L to colors))

        assertEquals(setOf("1|1.5"), store.raw()["cover_ratio"])
        assertEquals(setOf("1|10|20"), store.raw()["cover_colors"])
        assertEquals(mapOf(1L to 1.5f), adapter(store).read(MediaKind.MANGA).coverRatios)
        assertEquals(mapOf(1L to colors), adapter(store).read(MediaKind.MANGA).coverColors)

        adapter.setCoverRatios(mapOf(1L to 2.0f))
        adapter.setCoverColors(mapOf(1L to LibraryCoverColors(dominant = 30, text = 40)))

        assertEquals(setOf("1|2.0"), store.raw()["cover_ratio"])
        assertEquals(setOf("1|30|40"), store.raw()["cover_colors"])
        assertEquals(mapOf(1L to 2.0f), adapter(store).read(MediaKind.MANGA).coverRatios)
        assertEquals(
            mapOf(1L to LibraryCoverColors(dominant = 30, text = 40)),
            adapter(store).read(MediaKind.MANGA).coverColors,
        )

        adapter.setCoverRatios(emptyMap())
        adapter.setCoverColors(emptyMap())

        assertTrue(adapter(store).read(MediaKind.MANGA).coverRatios.isEmpty())
        assertTrue(adapter(store).read(MediaKind.MANGA).coverColors.isEmpty())
    }

    @Test
    fun `filter order reads and writes the j2k letters and completes missing groups`() {
        val store = FakePreferenceStore()

        store.put(key = "filter_order", value = "trud")
        val adapter = adapter(store)

        assertEquals(
            listOf(
                LibraryFilterItem.TRACKED,
                LibraryFilterItem.UNREAD,
                LibraryFilterItem.UNREAD_PROGRESS,
                LibraryFilterItem.DOWNLOADED,
                LibraryFilterItem.COMPLETED,
                LibraryFilterItem.SERIES_TYPE,
                LibraryFilterItem.BOOKMARKED,
            ),
            adapter.read(MediaKind.MANGA).filterOrder,
        )

        val custom =
            listOf(
                LibraryFilterItem.BOOKMARKED,
                LibraryFilterItem.SERIES_TYPE,
                LibraryFilterItem.TRACKED,
                LibraryFilterItem.COMPLETED,
                LibraryFilterItem.DOWNLOADED,
                LibraryFilterItem.UNREAD,
                LibraryFilterItem.UNREAD_PROGRESS,
            )

        adapter.setFilterOrder(custom)

        assertEquals("bmtcdru", store.raw()["filter_order"])
        assertEquals(custom, adapter.read(MediaKind.MANGA).filterOrder)
    }

    @Test
    fun `filter tutorial flag persists through the j2k key`() {
        val store = FakePreferenceStore()
        val adapter = adapter(store)

        assertFalse(adapter.read(MediaKind.MANGA).isFilterTutorialShown)

        adapter.setFilterTutorialShown(true)

        assertEquals(true, store.raw()["shown_filter_tutorial"])
        assertTrue(adapter.read(MediaKind.MANGA).isFilterTutorialShown)
        val stored = FakePreferenceStore().apply { put(key = "shown_filter_tutorial", value = true) }

        assertTrue(adapter(stored).read(MediaKind.MANGA).isFilterTutorialShown)
    }

    private fun adapter(store: FakePreferenceStore): LibraryPreferencesAdapter =
        LibraryPreferencesAdapter(
            Preferences(
                store = store,
                defaults = PreferenceDefaults(isDynamicColorAvailable = false),
            ),
        )
}
