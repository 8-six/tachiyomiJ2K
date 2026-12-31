package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.LibraryCategory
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

        val snapshot = adapter.read()

        assertEquals(LibraryLayout.COMFORTABLE_GRID, snapshot.display.layout)
        assertEquals(1f, snapshot.display.gridSize)
        assertEquals(LibraryGrouping.CATEGORY, snapshot.grouping)
        assertEquals(LibrarySorting(), snapshot.sorting)
        assertFalse(snapshot.filter.isActive)
        assertEquals(UnreadBadgeMode.COUNT, snapshot.badgeSettings.unreadMode)
        assertNull(snapshot.searchSuggestion)
        assertTrue(snapshot.isSmartMergeEnabled)
    }

    @Test
    fun `listening reloads once, then once for each change`() =
        runTest {
            val store = FakePreferenceStore()
            var reloads = 0

            backgroundScope.launch { adapter(store).changes().collect { reloads++ } }
            runCurrent()
            val atStart = reloads

            adapter(store).setGrouping(LibraryGrouping.TAG)
            runCurrent()

            assertEquals(1, atStart)
            assertEquals(2, reloads)
        }

    @Test
    fun `reads existing j2k keys`() {
        val store = FakePreferenceStore()

        store.put("last_used_category", 3)
        store.put("last_used_category_at_top", false)
        store.put("group_library_by", 2)
        store.put("pref_display_library_layout", 3)
        store.put("grid_size_float", 1.25f)
        store.put("uniform_grid", false)
        store.put("use_staggered_grid", true)
        store.put("outline_on_covers", false)
        store.put("compact_grid_authors", true)
        store.put("display_source_badge", true)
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

        val manga = adapter.read()

        assertEquals(3, manga.lastUsedCategoryOrder)
        assertFalse(manga.isLastUsedCategoryAtTop)
        assertEquals(LibraryGrouping.SOURCE, manga.grouping)
        assertEquals(LibraryLayout.COVER_ONLY_GRID, manga.display.layout)
        assertEquals(1.25f, manga.display.gridSize)
        assertFalse(manga.display.isUniformGrid)
        assertTrue(manga.display.isStaggeredGrid)
        assertFalse(manga.display.isOutlineOnCovers)
        assertTrue(manga.display.isCompactGridAuthors)
        assertTrue(manga.display.isSourceBadgeShown)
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

        val snapshot = adapter.read()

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
    fun `the library opens on the category chosen for it, unless it is hidden or none is`() {
        val categories = (1..3).map { id -> LibraryCategory(id = id.toLong(), name = "$id", order = id - 1) }
        val store = FakePreferenceStore()

        store.put("last_used_category", 1)
        adapter(store).openOnChosen(categories)
        assertEquals(1, store.raw()["last_used_category"])

        store.put("library_opening_category", 3)
        adapter(store).openOnChosen(categories)
        assertEquals(2, store.raw()["last_used_category"])

        store.put("last_used_category", 1)
        store.put("hidden_library_categories", setOf("3"))
        adapter(store).openOnChosen(categories)
        assertEquals(1, store.raw()["last_used_category"])
    }

    @Test
    fun `writes use the existing j2k keys`() {
        val store = FakePreferenceStore()
        val adapter = adapter(store)

        adapter.setLastUsedCategory(2)
        adapter.setLastUsedCategoryAtTop(false)
        adapter.setGrouping(LibraryGrouping.TAG)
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
                isSourceBadgeShown = true,
                isShowingEmptyCategoriesWhileFiltering = true,
                isShowingSearchSuggestions = true,
                isCollapsedDynamicAtBottom = true,
            ),
        )
        adapter.setCollapsedCategories(setOf(4L, 8L))
        adapter.setCollapsedDynamicGroups(setOf("1▄╪\t▄╪\t▄Action"))

        assertEquals(2, store.raw()["last_used_category"])
        assertEquals(false, store.raw()["last_used_category_at_top"])
        assertEquals(1, store.raw()["group_library_by"])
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

                    assertEquals(sorting, adapter.read().sorting)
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
        assertEquals("Blue Period", adapter.read().searchSuggestion)

        adapter.setSearchSuggestion(null)

        assertEquals("", store.raw()["library_search_suggestion"])
        assertNull(adapter.read().searchSuggestion)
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
        assertEquals(mapOf(1L to 1.5f), adapter(store).read().coverRatios)
        assertEquals(mapOf(1L to colors), adapter(store).read().coverColors)

        adapter.setCoverRatios(mapOf(1L to 2.0f))
        adapter.setCoverColors(mapOf(1L to LibraryCoverColors(dominant = 30, text = 40)))

        assertEquals(setOf("1|2.0"), store.raw()["cover_ratio"])
        assertEquals(setOf("1|30|40"), store.raw()["cover_colors"])
        assertEquals(mapOf(1L to 2.0f), adapter(store).read().coverRatios)
        assertEquals(
            mapOf(1L to LibraryCoverColors(dominant = 30, text = 40)),
            adapter(store).read().coverColors,
        )

        adapter.setCoverRatios(emptyMap())
        adapter.setCoverColors(emptyMap())

        assertTrue(adapter(store).read().coverRatios.isEmpty())
        assertTrue(adapter(store).read().coverColors.isEmpty())
    }

    @Test
    fun `the way to another category and the folded row have keys of their own`() {
        val store = FakePreferenceStore()
        val adapter = adapter(store)
        val before = adapter.read().display

        adapter.setDisplay(before.copy(categoryJump = LibraryCategoryJump.BUTTON, isCollapsedAsRow = false))
        val after = adapter.read().display

        assertEquals(LibraryCategoryJump.NONE, before.categoryJump)
        assertTrue(before.isCollapsedAsRow)
        assertEquals(LibraryCategoryJump.BUTTON, after.categoryJump)
        assertFalse(after.isCollapsedAsRow)
        assertEquals(2, store.raw()["library_category_jump"])
        assertEquals(false, store.raw()["library_collapsed_categories_as_row"])
    }

    private fun adapter(store: FakePreferenceStore): LibraryPreferencesAdapter =
        LibraryPreferencesAdapter(
            Preferences(
                store = store,
                defaults = PreferenceDefaults(isDynamicColorAvailable = false),
            ),
        )
}
