package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.ui.state.ToggleableState
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.backup.BackupRestoreReport
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.LibraryDownloadBadge
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.domain.library.LibrarySource
import eu.kanade.tachiyomi.domain.library.LibraryUnreadBadge
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.UnreadBadgeMode
import eu.kanade.tachiyomi.domain.library.UnreadFilter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongMethod", "LargeClass") // Scenario tests keep fixture setup, actions and assertions together.
class LibraryViewModelLibraryTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `category selection is persisted per kind and filters the displayed entries`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                // J2K narrows the list to the selected category only with every category hidden.
                fixture.store.put("show_all_categories", false)
                fixture.store.put("last_used_category", -1)
                fixture.store.put("novel_last_used_category", -1)
                val reading = fixture.createCategory("Reading", MediaKind.MANGA, order = 0)
                val later = fixture.createCategory("Later", MediaKind.MANGA, order = 1)
                val novelsA = fixture.createCategory("Novels A", MediaKind.NOVEL, order = 0)
                val novelsB = fixture.createCategory("Novels B", MediaKind.NOVEL, order = 1)
                val m1 = fixture.insertWork(path = "/m1", title = "Manga One", kind = MediaKind.MANGA)
                val m2 = fixture.insertWork(path = "/m2", title = "Manga Two", kind = MediaKind.MANGA)
                val n1 = fixture.insertWork(path = "/n1", title = "Novel One", kind = MediaKind.NOVEL)
                val n2 = fixture.insertWork(path = "/n2", title = "Novel Two", kind = MediaKind.NOVEL)

                fixture.attach(workId = m1, categoryId = reading)
                fixture.attach(workId = m2, categoryId = later)
                fixture.attach(workId = n1, categoryId = novelsA)
                fixture.attach(workId = n2, categoryId = novelsB)

                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                val initial = viewModel.state.value

                assertEquals(listOf("Reading", "Later"), initial.mangaCategories.map { it.name })
                assertEquals(listOf(1, 1), initial.mangaCategories.map { it.itemCount })
                assertEquals(listOf("Novels A", "Novels B"), initial.novelCategories.map { it.name })
                assertEquals(listOf("Manga One"), initial.titles())
                assertNull(initial.selectedCategoryId)

                viewModel.onEvent(LibraryEvent.CategorySelected(later))
                advanceUntilIdle()

                val laterState = viewModel.state.value

                assertEquals(later, laterState.selectedMangaCategoryId)
                assertEquals(listOf("Manga Two"), laterState.titles())
                assertFalse(laterState.isLastUsedCategoryAtTop)
                assertEquals(1, fixture.store.raw()["last_used_category"])
                assertEquals(false, fixture.store.raw()["last_used_category_at_top"])

                viewModel.onEvent(LibraryEvent.KindSelected(MediaKind.NOVEL))
                advanceUntilIdle()

                val novelState = viewModel.state.value

                assertEquals(MediaKind.NOVEL, novelState.selectedKind)
                assertEquals(listOf("Novel One"), novelState.titles())
                assertNull(novelState.selectedCategoryId)

                viewModel.onEvent(LibraryEvent.CategorySelected(novelsB))
                advanceUntilIdle()

                val novelSelected = viewModel.state.value

                assertEquals(novelsB, novelSelected.selectedNovelCategoryId)
                assertEquals(listOf("Novel Two"), novelSelected.titles())
                assertEquals(1, fixture.store.raw()["novel_last_used_category"])
                assertEquals(1, fixture.store.raw()["last_used_category"])
                assertEquals(false, fixture.store.raw()["novel_last_used_category_at_top"])

                viewModel.onEvent(LibraryEvent.KindSelected(MediaKind.MANGA))
                advanceUntilIdle()

                assertEquals(later, viewModel.state.value.selectedMangaCategoryId)
                assertEquals(
                    listOf("Manga Two"),
                    viewModel.state.value.titles(),
                )
            }
        }

    @Test
    fun `search filters sorting and kind filtering run through the domain pipeline`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                fixture.store.put("novel_last_used_category", -1)
                val blue = fixture.insertWork(path = "/blue", title = "Blue Period", kind = MediaKind.MANGA)
                val alpha =
                    fixture.insertWork(
                        path = "/alpha",
                        title = "Alpha",
                        kind = MediaKind.MANGA,
                        sourceId = 2L,
                    )

                fixture.insertWork(path = "/novel", title = "Blue Novel", kind = MediaKind.NOVEL)
                fixture.insertChapter(blue, "/blue/1", read = true)
                fixture.insertChapter(blue, "/blue/2", read = false)
                fixture.insertChapter(alpha, "/alpha/1", read = true)
                fixture.insertTag(blue, "Action")
                fixture.insertTag(alpha, "Drama")
                fixture.librarySources =
                    mapOf(
                        1L to LibrarySource(name = "Source One", languageTag = "en"),
                        2L to LibrarySource(name = "Source Two", languageTag = "ja"),
                    )

                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                assertEquals(
                    listOf("Alpha", "Blue Period"),
                    viewModel.state.value.titles(),
                )
                assertEquals(listOf("Action", "Drama"), viewModel.state.value.filterOptions.tags)

                viewModel.onEvent(LibraryEvent.SearchQueryChanged("blue"))
                advanceUntilIdle()

                assertEquals(
                    listOf("Blue Period"),
                    viewModel.state.value.titles(),
                )
                assertFalse(viewModel.state.value.hasNoResults)

                viewModel.onEvent(LibraryEvent.SearchSubmitted("blue"))
                viewModel.onEvent(LibraryEvent.SearchQueryChanged("tag:Action"))
                advanceUntilIdle()

                assertEquals(
                    listOf("Blue Period"),
                    viewModel.state.value.titles(),
                )
                assertEquals(listOf("blue"), viewModel.state.value.searchHistory)

                viewModel.onEvent(LibraryEvent.SearchQueryChanged("missing"))
                advanceUntilIdle()

                assertTrue(viewModel.state.value.hasNoResults)

                viewModel.onEvent(LibraryEvent.SearchCleared)
                advanceUntilIdle()

                assertEquals(
                    listOf("Alpha", "Blue Period"),
                    viewModel.state.value.titles(),
                )

                viewModel.onEvent(LibraryEvent.FilterChanged(LibraryFilter(tags = listOf("Action"))))
                advanceUntilIdle()

                assertEquals(
                    listOf("Blue Period"),
                    viewModel.state.value.titles(),
                )
                assertEquals(0, fixture.store.raw()["pref_filter_unread_key"])

                viewModel.onEvent(LibraryEvent.FilterReset)
                viewModel.onEvent(LibraryEvent.FilterChanged(LibraryFilter(unread = UnreadFilter.INCLUDE)))
                advanceUntilIdle()

                assertEquals(
                    listOf("Blue Period"),
                    viewModel.state.value.titles(),
                )
                assertEquals(1, fixture.store.raw()["pref_filter_unread_key"])

                viewModel.onEvent(LibraryEvent.FilterReset)
                viewModel
                    .onEvent(LibraryEvent.SortingChanged(LibrarySorting(sort = LibrarySort.TITLE, isAscending = false)))
                advanceUntilIdle()

                assertEquals(
                    listOf("Blue Period", "Alpha"),
                    viewModel.state.value.titles(),
                )
                assertEquals(0, fixture.store.raw()["library_sorting_mode"])
                assertEquals(false, fixture.store.raw()["library_sorting_ascending"])

                viewModel.onEvent(LibraryEvent.FilterChanged(LibraryFilter(sourceId = 1L)))
                advanceUntilIdle()

                assertEquals(
                    listOf("Blue Period"),
                    viewModel.state.value.titles(),
                )

                viewModel.onEvent(LibraryEvent.FilterReset)
                viewModel.onEvent(LibraryEvent.KindSelected(MediaKind.NOVEL))
                advanceUntilIdle()

                assertEquals(
                    listOf("Blue Novel"),
                    viewModel.state.value.titles(),
                )
            }
        }

    @Test
    fun `grouping dynamic collapse and category collapse are persisted using j2k keys`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                fixture.store.put("novel_last_used_category", -1)
                val first = fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)
                val second =
                    fixture.insertWork(
                        path = "/b",
                        title = "Beta",
                        kind = MediaKind.MANGA,
                        sourceId = 2L,
                    )

                fixture.insertTag(first, "Action")
                fixture.insertTag(second, "Drama")
                fixture.librarySources =
                    mapOf(
                        1L to LibrarySource(name = "Source One", languageTag = "en"),
                        2L to LibrarySource(name = "Source Two", languageTag = "ja"),
                    )
                val category = fixture.createCategory("Reading", MediaKind.MANGA, order = 0)

                fixture.store.put("last_used_category", -1)
                fixture.attach(workId = first, categoryId = category)

                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                viewModel.onEvent(LibraryEvent.GroupingChanged(LibraryGrouping.TAG))
                advanceUntilIdle()

                val tagState = viewModel.state.value

                assertEquals(LibraryGrouping.TAG, tagState.grouping)
                assertEquals(1, fixture.store.raw()["group_library_by"])
                assertEquals(listOf("Action", "Drama"), tagState.sections.map { it.title })
                val actionKey = "1▄╪\t▄╪\t▄Action"

                viewModel.onEvent(LibraryEvent.DynamicGroupCollapsedToggled(actionKey))
                advanceUntilIdle()

                assertTrue(
                    viewModel.state.value.sections
                        .first()
                        .isCollapsed,
                )
                assertEquals(setOf(actionKey), viewModel.state.value.collapsedDynamicGroups)
                assertEquals(setOf(actionKey), fixture.store.raw()["collapsed_dynamic_categories"])

                viewModel.onEvent(LibraryEvent.DynamicGroupCollapsedToggled(actionKey))
                advanceUntilIdle()

                assertFalse(
                    viewModel.state.value.sections
                        .first()
                        .isCollapsed,
                )
                assertEquals(emptySet<String>(), fixture.store.raw()["collapsed_dynamic_categories"])

                viewModel.onEvent(LibraryEvent.GroupingChanged(LibraryGrouping.SOURCE))
                viewModel.onEvent(LibraryEvent.CollapsedDynamicAtBottomChanged(true))
                advanceUntilIdle()

                val sourceState = viewModel.state.value

                assertEquals(LibraryGrouping.SOURCE, sourceState.grouping)
                assertEquals(2, fixture.store.raw()["group_library_by"])
                assertEquals(listOf("Source One", "Source Two"), sourceState.sections.map { it.title })
                val sourceKey = "2▄╪\t▄╪\t▄1"

                viewModel.onEvent(LibraryEvent.DynamicGroupCollapsedToggled(sourceKey))
                advanceUntilIdle()

                assertEquals(
                    listOf("Source Two", "Source One"),
                    viewModel.state.value.sections
                        .map { it.title },
                )
                assertTrue(
                    viewModel.state.value.sections
                        .last()
                        .isCollapsed,
                )
                assertEquals(true, fixture.store.raw()["collapsed_dynamic_at_bottom"])

                viewModel.onEvent(LibraryEvent.GroupingChanged(LibraryGrouping.CATEGORY))
                viewModel.onEvent(LibraryEvent.CategoryCollapsedToggled(category))
                advanceUntilIdle()

                assertEquals(setOf(category.toString()), fixture.store.raw()["collapsed_categories"])
                assertTrue(
                    viewModel.state.value.mangaCategories
                        .single()
                        .isCollapsed,
                )
                val categorySection =
                    viewModel.state.value.sections.single { section ->
                        section.collapseKey == category.toString()
                    }

                val uncategorizedSection =
                    viewModel.state.value.sections.single { section ->
                        section.collapseKey == "0"
                    }

                assertTrue(categorySection.isCollapsed)
                assertFalse(uncategorizedSection.isCollapsed)

                viewModel.onEvent(LibraryEvent.KindSelected(MediaKind.NOVEL))
                advanceUntilIdle()

                assertEquals(LibraryGrouping.CATEGORY, viewModel.state.value.grouping)
                viewModel.onEvent(LibraryEvent.GroupingChanged(LibraryGrouping.LANGUAGE))
                advanceUntilIdle()

                assertEquals(7, fixture.store.raw()["novel_group_library_by"])
                assertEquals(0, fixture.store.raw()["group_library_by"])
            }
        }

    @Test
    fun `display metadata manual order counts and badges follow entries and preferences`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                val a =
                    fixture.insertWork(
                        path = "/a",
                        title = "Alpha",
                        kind = MediaKind.MANGA,
                        author = "Author A",
                        artist = "Artist A",
                        thumbnailUrl = "https://example.test/a.jpg",
                    )
                val b = fixture.insertWork(path = "/b", title = "Beta", kind = MediaKind.MANGA)
                val category = fixture.createCategory("Ordered", MediaKind.MANGA, order = 0)

                fixture.store.put("last_used_category", -1)
                fixture.attach(workId = a, categoryId = category, position = 1)
                fixture.attach(workId = b, categoryId = category, position = 0)
                fixture.insertChapter(a, "/a/1", read = true)
                fixture.insertChapter(a, "/a/2", read = true)
                fixture.insertChapter(a, "/a/3", read = false)
                fixture.insertChapter(b, "/b/1", read = false)
                fixture.insertCustomCover(a)
                fixture.store.put("cover_ratio", setOf("$a|1.5"))
                fixture.store.put("cover_colors", setOf("$a|10|20"))
                fixture.downloaded = mapOf("/a" to 2)

                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                val state = viewModel.state.value
                val section = state.sections.single()
                val alpha = section.entries.first { item -> item.title == "Alpha" }
                val beta = section.entries.first { item -> item.title == "Beta" }

                assertEquals("Ordered", section.title)
                assertEquals(listOf("Beta", "Alpha"), section.entries.map { item -> item.title })
                assertEquals("Author A", alpha.author)
                assertEquals("Artist A", alpha.artist)
                assertEquals("https://example.test/a.jpg", alpha.coverUrl)
                assertTrue(alpha.hasCustomCover)
                assertFalse(beta.hasCustomCover)
                assertEquals(1, alpha.categoryPosition)
                assertEquals(0, beta.categoryPosition)
                assertEquals(2, alpha.readCount)
                assertEquals(3, alpha.totalCount)
                assertEquals(1, alpha.unreadCount)
                assertEquals(0, beta.readCount)
                assertEquals(1, beta.totalCount)
                assertEquals(1, beta.unreadCount)
                assertEquals(LibraryUnreadBadge.Count(1), alpha.badge.unread)
                assertEquals(LibraryUnreadBadge.Count(1), beta.badge.unread)
                assertEquals(mapOf(a to 1.5f), state.coverRatios)
                assertEquals(mapOf(a to LibraryCoverColors(dominant = 10, text = 20)), state.coverColors)

                viewModel.onEvent(
                    LibraryEvent.BadgeSettingsChanged(
                        LibraryBadgeSettings(
                            unreadMode = UnreadBadgeMode.DOT,
                            isDownloadBadgeShown = true,
                            isLanguageBadgeShown = true,
                        ),
                    ),
                )
                advanceUntilIdle()

                val dotted =
                    viewModel.state.value.sections
                        .single()
                        .entries
                        .associateBy { item -> item.title }

                assertEquals(LibraryUnreadBadge.Dot, dotted.getValue("Alpha").badge.unread)
                assertEquals(LibraryDownloadBadge.Count(2), dotted.getValue("Alpha").badge.download)
                assertEquals(LibraryDownloadBadge.Hidden, dotted.getValue("Beta").badge.download)
                assertEquals(1, fixture.store.raw()["unread_badge_type"])

                viewModel.onEvent(
                    LibraryEvent.SortingChanged(
                        LibrarySorting(sort = LibrarySort.TOTAL_CHAPTERS, isAscending = true),
                    ),
                )
                advanceUntilIdle()

                val totals =
                    viewModel.state.value.sections
                        .single()
                        .entries
                        .associateBy { item -> item.title }

                assertEquals(LibraryUnreadBadge.Dot, totals.getValue("Alpha").badge.unread)
                assertEquals(
                    listOf("Beta", "Alpha"),
                    viewModel.state.value.titles(),
                )
            }
        }

    @Test
    fun `backup import reports success failure and reloads entries`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                val importer =
                    LibraryBackupImporter { uri ->
                        if (uri == "content://bad") {
                            Result.failure(IllegalStateException("broken file"))
                        } else {
                            fixture.insertWork(path = "/imported", title = "Imported", kind = MediaKind.MANGA)
                            fixture.insertChapter(fixture.workId("/imported"), "/imported/1", read = false)
                            Result.success(
                                BackupRestoreReport(
                                    restoredWorks = 1,
                                    restoredCategories = 1,
                                    restoredChapters = 1,
                                    restoredHistoryEntries = 0,
                                    restoredTracks = 0,
                                    ignored = emptyList(),
                                ),
                            )
                        }
                    }

                val viewModel = fixture.viewModel(importer)

                advanceUntilIdle()

                assertTrue(
                    viewModel.state.value
                        .titles()
                        .isEmpty(),
                )

                viewModel.onEvent(LibraryEvent.ImportPicked("content://backup"))
                advanceUntilIdle()

                assertEquals(
                    LibraryImportStatus.Done(works = 1, chapters = 1, skipped = 0),
                    viewModel.state.value.importStatus,
                )
                assertEquals(
                    listOf("Imported"),
                    viewModel.state.value.titles(),
                )

                viewModel.onEvent(LibraryEvent.ImportPicked("content://bad"))
                advanceUntilIdle()

                assertEquals(LibraryImportStatus.Failed("broken file"), viewModel.state.value.importStatus)
                assertEquals(
                    listOf("Imported"),
                    viewModel.state.value.titles(),
                )

                viewModel.onEvent(LibraryEvent.ImportStatusDismissed)
                advanceUntilIdle()
                assertEquals(LibraryImportStatus.Idle, viewModel.state.value.importStatus)
            }
        }

    @Test
    fun `load failure is exposed and retry recovers`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)
                fixture.store.readFailure = IllegalStateException("preferences unavailable")

                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                assertEquals(LibraryLoadError.PREFERENCES, viewModel.state.value.error)
                assertFalse(viewModel.state.value.isLoading)

                viewModel.onEvent(LibraryEvent.SortingChanged(LibrarySorting(sort = LibrarySort.LAST_READ)))
                advanceUntilIdle()

                assertEquals(LibraryLoadError.PREFERENCES, viewModel.state.value.error)

                fixture.store.readFailure = null
                viewModel.onEvent(LibraryEvent.RetryRequested)
                advanceUntilIdle()

                assertNull(viewModel.state.value.error)
                assertFalse(viewModel.state.value.isLoading)
                assertEquals(
                    listOf("Alpha"),
                    viewModel.state.value.titles(),
                )
            }
        }

    @Test
    fun `invalid preferences do not prevent loading`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", 999)
                fixture.store.put("pref_display_library_layout", 99)
                fixture.store.put("library_sorting_mode", 99)
                fixture.store.put("group_library_by", 99)
                fixture.store.put("pref_filter_unread_key", 99)
                fixture.store.put("pref_filter_downloaded_key", -9)
                fixture.store.put("pref_filter_manga_type_key", 99)
                fixture.store.put("unread_badge_type", 99)
                fixture.store.put("collapsed_categories", setOf("garbage"))
                fixture.store.put("cover_ratio", setOf("garbage"))
                fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)

                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                val state = viewModel.state.value

                assertNull(state.error)
                assertEquals(listOf("Alpha"), state.titles())
                assertEquals(LibraryLayout.COMFORTABLE_GRID, state.display.layout)
                assertEquals(LibrarySort.TITLE, state.sorting.sort)
                assertEquals(LibraryGrouping.CATEGORY, state.grouping)
                assertFalse(state.filter.isActive)
                assertTrue(state.collapsedCategoryIds.isEmpty())
                assertTrue(state.coverRatios.isEmpty())
            }
        }

    @Test
    fun `preference changes after the sixteenth flow update the state`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                assertEquals(LibrarySort.TITLE, viewModel.state.value.sorting.sort)
                assertFalse(viewModel.state.value.display.isCollapsedDynamicAtBottom)

                fixture.store.put("library_sorting_mode", 1)
                fixture.store.put("collapsed_dynamic_at_bottom", true)
                advanceUntilIdle()

                assertEquals(LibrarySort.LAST_READ, viewModel.state.value.sorting.sort)
                assertTrue(viewModel.state.value.display.isCollapsedDynamicAtBottom)
            }
        }

    @Test
    fun `retry restores preferences collectors and stream emissions after an error`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                fixture.store.put("pref_display_library_layout", 0)
                fixture.store.put("pref_filter_unread_key", 1)
                val alpha = fixture.insertWork(path = "/alpha", title = "Alpha", kind = MediaKind.MANGA)

                fixture.insertChapter(alpha, "/alpha/1", read = false)
                fixture.store.readFailure = IllegalStateException("preferences unavailable")
                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                assertEquals(LibraryLoadError.PREFERENCES, viewModel.state.value.error)
                fixture.store.readFailure = null
                val beta = fixture.insertWork(path = "/beta", title = "Beta", kind = MediaKind.MANGA)

                fixture.insertChapter(beta, "/beta/1", read = false)
                viewModel.onEvent(LibraryEvent.RetryRequested)
                advanceUntilIdle()

                val recovered = viewModel.state.value

                assertNull(recovered.error)
                assertFalse(recovered.isLoading)
                assertEquals(LibraryLayout.LIST, recovered.display.layout)
                assertEquals(UnreadFilter.INCLUDE, recovered.filter.unread)
                assertEquals(listOf("Alpha", "Beta"), recovered.titles())

                val gamma = fixture.insertWork(path = "/gamma", title = "Gamma", kind = MediaKind.MANGA)

                fixture.insertChapter(gamma, "/gamma/1", read = false)
                advanceUntilIdle()

                assertEquals(
                    listOf("Alpha", "Beta", "Gamma"),
                    viewModel.state.value.titles(),
                )
            }
        }

    @Test
    fun `filtering and search hide or show empty categories and fall back selection`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                val reading = fixture.createCategory("Reading", MediaKind.MANGA, order = 0)
                val later = fixture.createCategory("Later", MediaKind.MANGA, order = 1)
                val blue = fixture.insertWork(path = "/blue", title = "Blue Period", kind = MediaKind.MANGA)
                val alpha = fixture.insertWork(path = "/alpha", title = "Alpha", kind = MediaKind.MANGA)

                fixture.insertTag(blue, "Action")
                fixture.insertTag(alpha, "Drama")
                fixture.attach(workId = blue, categoryId = reading)
                fixture.attach(workId = alpha, categoryId = later)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(LibraryEvent.CategorySelected(later))
                advanceUntilIdle()
                assertEquals(later, viewModel.state.value.selectedMangaCategoryId)

                viewModel.onEvent(LibraryEvent.FilterChanged(LibraryFilter(tags = listOf("Action"))))
                advanceUntilIdle()

                val filtered = viewModel.state.value

                assertNull(filtered.selectedMangaCategoryId)
                assertEquals(listOf("Reading"), filtered.mangaCategories.map { tab -> tab.name })
                assertEquals(listOf(1), filtered.mangaCategories.map { tab -> tab.itemCount })
                assertEquals(listOf("Reading"), filtered.sections.map { section -> section.title })
                assertEquals(listOf("Blue Period"), filtered.titles())

                viewModel.onEvent(LibraryEvent.ShowEmptyCategoriesFilteringChanged(true))
                viewModel.onEvent(LibraryEvent.CategorySelected(null))
                advanceUntilIdle()

                val shown = viewModel.state.value

                assertEquals(listOf("Reading", "Later"), shown.mangaCategories.map { tab -> tab.name })
                assertEquals(listOf(1, 0), shown.mangaCategories.map { tab -> tab.itemCount })
                assertEquals(listOf("Reading", "Later"), shown.sections.map { section -> section.title })
                assertTrue(
                    shown.sections
                        .last()
                        .entries
                        .isEmpty(),
                )

                viewModel.onEvent(LibraryEvent.FilterReset)
                viewModel.onEvent(LibraryEvent.CategorySelected(null))
                viewModel.onEvent(LibraryEvent.SearchQueryChanged("Alpha"))
                advanceUntilIdle()

                val searched = viewModel.state.value

                assertEquals(listOf(0, 1), searched.mangaCategories.map { tab -> tab.itemCount })
                // The option is about filters: a search lists only the categories with a match.
                assertEquals(listOf("Later"), searched.sections.map { section -> section.title })
                assertEquals(listOf("Alpha"), searched.titles())

                viewModel.onEvent(LibraryEvent.ShowEmptyCategoriesFilteringChanged(false))
                advanceUntilIdle()

                val hidden = viewModel.state.value

                assertEquals(listOf("Later"), hidden.mangaCategories.map { tab -> tab.name })
                assertEquals(listOf(1), hidden.mangaCategories.map { tab -> tab.itemCount })
                assertEquals(listOf("Later"), hidden.sections.map { section -> section.title })
            }
        }

    @Test
    fun `category sort override controls total chapter badges`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                val totals = fixture.createCategory(name = "Totals", kind = MediaKind.MANGA, order = 0, mangaSort = 'i')
                val titles = fixture.createCategory("Titles", MediaKind.MANGA, order = 1)
                val alpha = fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)
                val beta = fixture.insertWork(path = "/b", title = "Beta", kind = MediaKind.MANGA)

                fixture.attach(workId = alpha, categoryId = totals)
                fixture.attach(workId = beta, categoryId = titles)
                fixture.insertChapter(alpha, "/a/1", read = true)
                fixture.insertChapter(alpha, "/a/2", read = true)
                fixture.insertChapter(alpha, "/a/3", read = false)
                fixture.insertChapter(beta, "/b/1", read = true)
                fixture.insertChapter(beta, "/b/2", read = true)
                fixture.insertChapter(beta, "/b/3", read = true)
                fixture.insertChapter(beta, "/b/4", read = false)
                fixture.insertChapter(beta, "/b/5", read = false)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                val items =
                    viewModel.state.value.sections
                        .flatMap { section -> section.entries }
                        .associateBy { item -> item.title }

                assertEquals(LibraryUnreadBadge.Count(3), items.getValue("Alpha").badge.unread)
                assertEquals(LibraryUnreadBadge.Count(2), items.getValue("Beta").badge.unread)
            }
        }

    @Test
    fun `a header sort is saved on its category and reorders only that section`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                val reading = fixture.createCategory(name = "Reading", kind = MediaKind.MANGA, order = 0)
                val later = fixture.createCategory(name = "Later", kind = MediaKind.MANGA, order = 1)
                val alpha = fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)
                val beta = fixture.insertWork(path = "/b", title = "Beta", kind = MediaKind.MANGA)
                val gamma = fixture.insertWork(path = "/c", title = "Gamma", kind = MediaKind.MANGA)
                val delta = fixture.insertWork(path = "/d", title = "Delta", kind = MediaKind.MANGA)

                fixture.attach(workId = alpha, categoryId = reading)
                fixture.attach(workId = beta, categoryId = reading)
                fixture.attach(workId = gamma, categoryId = later)
                fixture.attach(workId = delta, categoryId = later)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(
                    LibraryEvent.CategorySortChanged(
                        categoryId = reading,
                        sorting = LibrarySorting(sort = LibrarySort.TITLE, isAscending = false),
                    ),
                )
                advanceUntilIdle()

                val sections = viewModel.state.value.sections
                val readingSection = sections.first { section -> section.title == "Reading" }
                val laterSection = sections.first { section -> section.title == "Later" }

                assertEquals(listOf("Beta", "Alpha"), readingSection.entries.map { item -> item.title })
                assertEquals(LibrarySorting(sort = LibrarySort.TITLE, isAscending = false), readingSection.sorting)
                assertEquals(listOf("Delta", "Gamma"), laterSection.entries.map { item -> item.title })
                assertEquals(
                    'b',
                    fixture.categories
                        .getCategory(CategoryKey(kind = MediaKind.MANGA, name = "Reading"))
                        ?.mangaSort,
                )
            }
        }

    @Test
    fun `a drag into another category moves the entry there in place and undo puts it back`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                val reading = fixture.createCategory(name = "Reading", kind = MediaKind.MANGA, order = 0)
                val planned = fixture.createCategory(name = "Planned", kind = MediaKind.MANGA, order = 1)

                for (
                (path, title, category) in
                listOf(
                    Triple(first = "/a", second = "Alpha", third = reading),
                    Triple(first = "/b", second = "Beta", third = reading),
                    Triple(first = "/c", second = "Gamma", third = planned),
                    Triple(first = "/d", second = "Delta", third = planned),
                )
                ) {
                    fixture.attach(
                        workId = fixture.insertWork(path = path, title = title, kind = MediaKind.MANGA),
                        categoryId = category,
                    )
                }

                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                fun titles() =
                    viewModel.state.value.sections
                        .associate { section -> section.title to section.entries.map { item -> item.title } }

                val keys =
                    viewModel.state.value.sections
                        .flatMap { section -> section.entries }
                        .associate { item -> item.title to item.key }

                val move =
                    LibraryEvent.EntryMovedToCategory(
                        key = keys.getValue("Alpha"),
                        fromCategoryId = reading,
                        toCategoryId = planned,
                        keys = listOf("Gamma", "Alpha", "Delta").map(keys::getValue),
                        fromKeys = listOf("Alpha", "Beta").map(keys::getValue),
                    )

                viewModel.onEvent(move)
                advanceUntilIdle()

                assertEquals(
                    mapOf("Reading" to listOf("Beta"), "Planned" to listOf("Gamma", "Alpha", "Delta")),
                    titles(),
                )

                viewModel.onEvent(move.undone())
                advanceUntilIdle()

                assertEquals(
                    mapOf("Reading" to listOf("Alpha", "Beta"), "Planned" to listOf("Gamma", "Delta")),
                    titles(),
                )
            }
        }

    @Test
    fun `a drag saves the category order and a second drag is shown too`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                val reading = fixture.createCategory(name = "Reading", kind = MediaKind.MANGA, order = 0)

                for ((path, title) in listOf("/a" to "Alpha", "/b" to "Beta", "/c" to "Gamma")) {
                    fixture.attach(
                        workId = fixture.insertWork(path = path, title = title, kind = MediaKind.MANGA),
                        categoryId = reading,
                    )
                }

                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                fun titles() =
                    viewModel.state.value.sections
                        .single()
                        .entries
                        .map { item -> item.title }

                fun rearrange(vararg titles: String) {
                    val keys =
                        viewModel.state.value.sections
                            .single()
                            .entries
                            .associate { item -> item.title to item.key }

                    viewModel.onEvent(
                        LibraryEvent.CategoryRearranged(categoryId = reading, keys = titles.map(keys::getValue)),
                    )
                }

                rearrange("Gamma", "Alpha", "Beta")
                advanceUntilIdle()

                assertEquals(listOf("Gamma", "Alpha", "Beta"), titles())
                assertEquals(
                    LibrarySort.DRAG_AND_DROP,
                    viewModel.state.value.sections
                        .single()
                        .sorting
                        .sort,
                )

                rearrange("Beta", "Gamma", "Alpha")
                advanceUntilIdle()

                assertEquals(listOf("Beta", "Gamma", "Alpha"), titles())
                assertEquals(
                    null,
                    fixture.categories
                        .getCategory(CategoryKey(kind = MediaKind.MANGA, name = "Reading"))
                        ?.mangaSort,
                )
            }
        }

    @Test
    fun `publication and tracking collapse keys are stable and restore collapse`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                fixture.store.put("group_library_by", 3)
                val completedKey = "3▄╪\t▄╪\t▄COMPLETED"
                val trackingKey = "4▄╪\t▄╪\t▄READING"

                fixture.store.put("collapsed_dynamic_categories", setOf(completedKey))
                val work = fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA, status = 2L)

                fixture.insertTracking(workId = work, syncId = 1L, status = 1L)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                val publication =
                    viewModel.state.value.sections
                        .single()

                assertEquals("COMPLETED", publication.title)
                assertEquals(completedKey, publication.collapseKey)
                assertTrue(publication.isCollapsed)

                viewModel.onEvent(LibraryEvent.GroupingChanged(LibraryGrouping.TRACKING_STATUS))
                advanceUntilIdle()

                val tracking =
                    viewModel.state.value.sections
                        .single()

                assertEquals("READING", tracking.title)
                assertEquals(trackingKey, tracking.collapseKey)
                assertFalse(tracking.isCollapsed)

                viewModel.onEvent(LibraryEvent.DynamicGroupCollapsedToggled(trackingKey))
                advanceUntilIdle()

                assertTrue(
                    viewModel.state.value.sections
                        .single()
                        .isCollapsed,
                )
                assertEquals(setOf(completedKey, trackingKey), fixture.store.raw()["collapsed_dynamic_categories"])

                val recreated = fixture.viewModel()

                advanceUntilIdle()

                assertEquals(
                    trackingKey,
                    recreated.state.value.sections
                        .single()
                        .collapseKey,
                )
                assertTrue(
                    recreated.state.value.sections
                        .single()
                        .isCollapsed,
                )
            }
        }

    @Test
    fun `session filters reset and do not survive view model recreation`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(
                    LibraryEvent.FilterChanged(
                        LibraryFilter(
                            trackerId = 7L,
                            tags = listOf("Action"),
                            sourceId = 1L,
                            languageTag = "en",
                        ),
                    ),
                )
                advanceUntilIdle()

                val filtered = viewModel.state.value.filter

                assertEquals(7L, filtered.trackerId)
                assertEquals(listOf("Action"), filtered.tags)
                assertEquals(1L, filtered.sourceId)
                assertEquals("en", filtered.languageTag)
                assertTrue(viewModel.state.value.isFilterActive)

                val recreated = fixture.viewModel()

                advanceUntilIdle()
                assertEquals(LibraryFilter(), recreated.state.value.filter)

                viewModel.onEvent(LibraryEvent.FilterReset)
                advanceUntilIdle()
                assertEquals(LibraryFilter(), viewModel.state.value.filter)
            }
        }

    @Test
    fun `search suggestion persists while history is session scoped with a limit`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(LibraryEvent.SearchSuggestionChanged("Blue Period"))
                advanceUntilIdle()

                assertEquals("Blue Period", viewModel.state.value.searchSuggestion)
                assertEquals("Blue Period", fixture.store.raw()["library_search_suggestion"])

                val recreated = fixture.viewModel()

                advanceUntilIdle()
                assertEquals("Blue Period", recreated.state.value.searchSuggestion)
                assertTrue(
                    recreated.state.value.searchHistory
                        .isEmpty(),
                )

                for (index in 1..12) {
                    viewModel.onEvent(LibraryEvent.SearchSubmitted("query-$index"))
                }

                advanceUntilIdle()
                assertEquals(10, viewModel.state.value.searchHistory.size)
                assertEquals(
                    "query-12",
                    viewModel.state.value.searchHistory
                        .first(),
                )
                assertEquals(
                    "query-3",
                    viewModel.state.value.searchHistory
                        .last(),
                )

                val recreatedAfterSearch = fixture.viewModel()

                advanceUntilIdle()
                assertTrue(
                    recreatedAfterSearch.state.value.searchHistory
                        .isEmpty(),
                )

                viewModel.onEvent(LibraryEvent.SearchHistoryCleared)
                viewModel.onEvent(LibraryEvent.SearchSuggestionChanged(null))
                advanceUntilIdle()

                assertTrue(
                    viewModel.state.value.searchHistory
                        .isEmpty(),
                )
                assertNull(viewModel.state.value.searchSuggestion)
                assertEquals("", fixture.store.raw()["library_search_suggestion"])
            }
        }

    @Test
    fun `cover ratio and color events persist update remove and survive recreation`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                val work = fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(LibraryEvent.CoverRatioChanged(work, 1.5f))
                viewModel.onEvent(
                    LibraryEvent.CoverColorsChanged(
                        work,
                        LibraryCoverColors(dominant = 10, text = 20),
                    ),
                )
                advanceUntilIdle()

                assertEquals(mapOf(work to 1.5f), viewModel.state.value.coverRatios)
                assertEquals(
                    mapOf(work to LibraryCoverColors(dominant = 10, text = 20)),
                    viewModel.state.value.coverColors,
                )
                assertEquals(setOf("$work|1.5"), fixture.store.raw()["cover_ratio"])
                assertEquals(setOf("$work|10|20"), fixture.store.raw()["cover_colors"])

                val recreated = fixture.viewModel()

                advanceUntilIdle()
                assertEquals(mapOf(work to 1.5f), recreated.state.value.coverRatios)
                assertEquals(
                    mapOf(work to LibraryCoverColors(dominant = 10, text = 20)),
                    recreated.state.value.coverColors,
                )

                viewModel.onEvent(LibraryEvent.CoverRatioChanged(work, 2f))
                viewModel.onEvent(
                    LibraryEvent.CoverColorsChanged(
                        work,
                        LibraryCoverColors(dominant = 30, text = 40),
                    ),
                )
                advanceUntilIdle()

                assertEquals(mapOf(work to 2f), viewModel.state.value.coverRatios)
                assertEquals(setOf("$work|2.0"), fixture.store.raw()["cover_ratio"])
                assertEquals(setOf("$work|30|40"), fixture.store.raw()["cover_colors"])

                viewModel.onEvent(LibraryEvent.CoverRatioChanged(work, Float.NaN))
                viewModel.onEvent(LibraryEvent.CoverRatioChanged(work, -1f))
                advanceUntilIdle()

                assertEquals(mapOf(work to 2f), viewModel.state.value.coverRatios)
                assertEquals(setOf("$work|2.0"), fixture.store.raw()["cover_ratio"])

                viewModel.onEvent(LibraryEvent.CoverRatioChanged(work, null))
                viewModel.onEvent(LibraryEvent.CoverColorsChanged(work, null))
                advanceUntilIdle()

                assertTrue(
                    viewModel.state.value.coverRatios
                        .isEmpty(),
                )
                assertTrue(
                    viewModel.state.value.coverColors
                        .isEmpty(),
                )
                assertEquals(emptySet<String>(), fixture.store.raw()["cover_ratio"])
                assertEquals(emptySet<String>(), fixture.store.raw()["cover_colors"])
            }
        }

    @Test
    fun `the default category keeps its own sort across a restart`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)
                fixture.insertWork(path = "/b", title = "Beta", kind = MediaKind.MANGA)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(
                    LibraryEvent.CategorySortChanged(
                        categoryId = 0L,
                        sorting =
                            viewModel.state.value.sorting
                                .copy(sort = LibrarySort.TITLE, isAscending = false),
                    ),
                )
                advanceUntilIdle()

                assertEquals(listOf("Beta", "Alpha"), viewModel.state.value.titles())
                // The library sort is left alone.
                assertTrue(viewModel.state.value.sorting.isAscending)

                val restarted = fixture.viewModel()

                advanceUntilIdle()

                assertEquals(listOf("Beta", "Alpha"), restarted.state.value.titles())
                assertFalse(
                    restarted.state.value.sections
                        .single()
                        .sorting
                        .isAscending,
                )
            }
        }

    @Test
    fun `a drag in the default category is kept across a restart`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                val a = fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)
                val b = fixture.insertWork(path = "/b", title = "Beta", kind = MediaKind.MANGA)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                val dragged =
                    viewModel.state.value.sections
                        .single()
                        .entries
                        .map { item -> item.key }
                        .reversed()

                viewModel.onEvent(LibraryEvent.CategoryRearranged(categoryId = 0L, keys = dragged))
                advanceUntilIdle()

                assertEquals("$b/$a", fixture.store.raw()["default_manga_order"])

                val restarted = fixture.viewModel()

                advanceUntilIdle()

                assertEquals(listOf("Beta", "Alpha"), restarted.state.value.titles())
                assertEquals(
                    LibrarySort.DRAG_AND_DROP,
                    restarted.state.value.sections
                        .single()
                        .sorting
                        .sort,
                )
            }
        }

    @Test
    fun `default category order zero selects the matching category when present`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                // J2K narrows the list to the selected category only with every category hidden.
                fixture.store.put("show_all_categories", false)
                val reading = fixture.createCategory("Reading", MediaKind.MANGA, order = 0)
                val inside = fixture.insertWork(path = "/inside", title = "Inside", kind = MediaKind.MANGA)

                fixture.insertWork(path = "/outside", title = "Outside", kind = MediaKind.MANGA)
                fixture.attach(workId = inside, categoryId = reading)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                assertEquals(reading, viewModel.state.value.selectedMangaCategoryId)
                assertEquals(
                    listOf("Inside"),
                    viewModel.state.value.titles(),
                )
            }
        }

    @Test
    fun `default category order zero falls back to all without a matching category`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.createCategory("Later", MediaKind.MANGA, order = 1)
                fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)
                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                assertNull(viewModel.state.value.selectedMangaCategoryId)
                assertEquals(
                    listOf("Alpha"),
                    viewModel.state.value.titles(),
                )
            }
        }

    @Test
    fun `marking the picked works read ends the selection and undo puts the chapters back`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                val a = fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)
                val b = fixture.insertWork(path = "/b", title = "Beta", kind = MediaKind.MANGA)

                fixture.insertChapter(a, "/a/1", read = true)
                fixture.insertChapter(a, "/a/2", read = false)
                fixture.insertChapter(b, "/b/1", read = false)

                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                val alpha =
                    viewModel.state.value.sections
                        .single()
                        .entries
                        .first { item -> item.title == "Alpha" }

                viewModel.onEvent(LibraryEvent.EntrySelectionToggled(alpha.key))
                viewModel.onEvent(LibraryEvent.SelectionMarkedRead(isRead = true))
                advanceUntilIdle()

                val marked = viewModel.state.value
                val notice = checkNotNull(marked.notice)

                assertEquals(LibraryNotice.ReadMarked(id = notice.id, isRead = true), notice)
                assertFalse(marked.isSelecting)
                assertEquals(listOf(0, 1), marked.unreadCounts())

                viewModel.onEvent(LibraryEvent.NoticeUndone(notice))
                advanceUntilIdle()

                assertNull(viewModel.state.value.notice)
                assertEquals(listOf(1, 1), viewModel.state.value.unreadCounts())
                assertTrue(fixture.tracking.markedRead.isEmpty())

                // A mark that stays reaches the trackers once its snackbar goes.
                viewModel.onEvent(LibraryEvent.EntrySelectionToggled(alpha.key))
                viewModel.onEvent(LibraryEvent.SelectionMarkedRead(isRead = true))
                advanceUntilIdle()
                viewModel.onEvent(LibraryEvent.NoticeDismissed(checkNotNull(viewModel.state.value.notice)))
                advanceUntilIdle()

                assertEquals(listOf(listOf("/a/2")), fixture.tracking.markedRead)
            }
        }

    @Test
    fun `moving the picked works between categories ends the selection and undo puts them back`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                val reading = fixture.createCategory("Reading", MediaKind.MANGA, order = 0)
                val later = fixture.createCategory("Later", MediaKind.MANGA, order = 1)
                val a = fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)
                val b = fixture.insertWork(path = "/b", title = "Beta", kind = MediaKind.MANGA)

                fixture.attach(workId = a, categoryId = reading)
                fixture.attach(workId = b, categoryId = reading)

                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                val alpha =
                    viewModel.state.value.sections
                        .flatMap { section -> section.entries }
                        .first { item -> item.title == "Alpha" }

                viewModel.onEvent(LibraryEvent.EntrySelectionToggled(alpha.key))
                advanceUntilIdle()

                val picks = viewModel.state.value.categoryPicks()

                assertEquals(
                    listOf(ToggleableState.On, ToggleableState.Off),
                    picks.items.map { pick -> pick.state },
                )

                val laterKey = picks.items[1].key
                val change = LibraryCategoryChange(added = setOf(laterKey), removed = setOf(picks.items[0].key))

                viewModel.onEvent(LibraryEvent.SelectionCategoriesSet(change = change, movedTo = laterKey.name))
                advanceUntilIdle()

                val moved = viewModel.state.value
                val notice = checkNotNull(moved.notice)

                assertEquals(LibraryNotice.CategoriesSet(id = notice.id, movedTo = "Later"), notice)
                assertFalse(moved.isSelecting)
                assertEquals(listOf(1, 1), moved.mangaCategories.map { category -> category.itemCount })

                viewModel.onEvent(LibraryEvent.NoticeUndone(notice))
                advanceUntilIdle()

                assertEquals(
                    listOf(2, 0),
                    viewModel.state.value.mangaCategories
                        .map { category -> category.itemCount },
                )
                assertEquals(
                    later,
                    viewModel.state.value.mangaCategories[1]
                        .id,
                )
            }
        }

    @Test
    fun `removing the picked works deletes their downloads only after the snackbar and undo restores them`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)
                fixture.insertWork(path = "/b", title = "Beta", kind = MediaKind.MANGA)

                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                val alpha = viewModel.state.value.titled("Alpha")

                viewModel.onEvent(LibraryEvent.EntrySelectionToggled(alpha.key))
                viewModel.onEvent(LibraryEvent.SelectionRemoved(isFromLibrary = true))
                advanceUntilIdle()

                val removed = checkNotNull(viewModel.state.value.notice)

                assertEquals(LibraryNotice.Removed(id = removed.id), removed)
                assertEquals(listOf("Beta"), viewModel.state.value.libraryTitles())
                assertEquals(emptyList<Set<WorkKey>>(), fixture.downloads.deleted)

                viewModel.onEvent(LibraryEvent.NoticeUndone(removed))
                advanceUntilIdle()

                assertEquals(listOf("Alpha", "Beta"), viewModel.state.value.libraryTitles())

                viewModel.onEvent(LibraryEvent.EntrySelectionToggled(alpha.key))
                viewModel.onEvent(LibraryEvent.SelectionRemoved(isFromLibrary = true))
                advanceUntilIdle()
                viewModel.onEvent(LibraryEvent.NoticeDismissed(checkNotNull(viewModel.state.value.notice)))
                advanceUntilIdle()

                assertEquals(listOf(setOf(alpha.key)), fixture.downloads.deleted)
                assertEquals(listOf("Beta"), viewModel.state.value.libraryTitles())
            }
        }

    @Test
    fun `a removal still pending when the screen goes deletes its downloads once`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)

                val store = ViewModelStore()
                val viewModel =
                    ViewModelProvider.create(store, viewModelFactory { initializer { fixture.viewModel() } })[
                        LibraryViewModel::class,
                    ]

                advanceUntilIdle()

                val alpha = viewModel.state.value.titled("Alpha")

                viewModel.onEvent(LibraryEvent.EntrySelectionToggled(alpha.key))
                viewModel.onEvent(LibraryEvent.SelectionRemoved(isFromLibrary = true))
                advanceUntilIdle()
                store.clear()

                assertEquals(listOf(setOf(alpha.key)), fixture.downloads.detached)
                assertEquals(emptyList<Set<WorkKey>>(), fixture.downloads.deleted)
            }
        }

    @Test
    fun `removing only the downloads keeps the works and download unread queues their chapters`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                fixture.store.put("last_used_category", -1)
                fixture.insertWork(path = "/a", title = "Alpha", kind = MediaKind.MANGA)

                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                val alpha = viewModel.state.value.titled("Alpha")

                viewModel.onEvent(LibraryEvent.EntrySelectionToggled(alpha.key))
                viewModel.onEvent(LibraryEvent.SelectionRemoved(isFromLibrary = false))
                advanceUntilIdle()

                val deleted = checkNotNull(viewModel.state.value.notice)

                assertEquals(LibraryNotice.DownloadsDeleted(id = deleted.id), deleted)
                assertFalse(deleted.isUndoable)
                assertEquals(listOf(setOf(alpha.key)), fixture.downloads.deleted)
                assertEquals(listOf("Alpha"), viewModel.state.value.libraryTitles())

                viewModel.onEvent(LibraryEvent.EntrySelectionToggled(alpha.key))
                viewModel.onEvent(LibraryEvent.SelectionDownloaded)
                advanceUntilIdle()

                val queued = checkNotNull(viewModel.state.value.notice)

                assertEquals(LibraryNotice.DownloadsQueued(id = queued.id, count = 2), queued)
                assertEquals(listOf(setOf(alpha.key)), fixture.downloads.downloaded)
                assertFalse(viewModel.state.value.isSelecting)
            }
        }

    @Test
    fun `filter order is persisted and restored through the j2k key`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                assertEquals(LibraryFilterItem.DEFAULT_ORDER, viewModel.state.value.filterOrder)

                val order =
                    listOf(
                        LibraryFilterItem.TRACKED,
                        LibraryFilterItem.BOOKMARKED,
                        LibraryFilterItem.SERIES_TYPE,
                        LibraryFilterItem.COMPLETED,
                        LibraryFilterItem.DOWNLOADED,
                        LibraryFilterItem.UNREAD,
                        LibraryFilterItem.UNREAD_PROGRESS,
                    )

                viewModel.onEvent(LibraryEvent.FilterOrderChanged(order))
                advanceUntilIdle()

                assertEquals("tbmcdru", fixture.store.raw()["filter_order"])
                assertEquals(order, viewModel.state.value.filterOrder)

                val restored = fixture.viewModel()

                advanceUntilIdle()

                assertEquals(order, restored.state.value.filterOrder)
                assertEquals(listOf(SeriesType.MANGA), restored.state.value.filterOptions.seriesTypes)
            }
        }

    @Test
    fun `filter tutorial dismissal is persisted and restored through the j2k key`() =
        runTest(main.testDispatcher) {
            withLibrary(testScheduler) { fixture ->
                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                assertFalse(viewModel.state.value.isFilterTutorialShown)

                viewModel.onEvent(LibraryEvent.FilterTutorialDismissed)
                advanceUntilIdle()

                assertEquals(true, fixture.store.raw()["shown_filter_tutorial"])
                assertTrue(viewModel.state.value.isFilterTutorialShown)

                val restored = fixture.viewModel()

                advanceUntilIdle()

                assertTrue(restored.state.value.isFilterTutorialShown)
            }
        }

    private fun LibraryUiState.titled(title: String): LibraryEntryItem =
        sections
            .flatMap { section -> section.entries }
            .first { item -> item.title == title }

    private fun LibraryUiState.libraryTitles(): List<String> =
        sections
            .asSequence()
            .flatMap { section -> section.entries }
            .map { item -> item.title }
            .sorted()
            .toList()

    private fun LibraryUiState.unreadCounts(): List<Int> =
        sections
            .single()
            .entries
            .sortedBy { item -> item.title }
            .map { item -> item.unreadCount }

    @Test
    fun `nothing is read while no screen shows the library, and it catches up when one does`() =
        runTest {
            withLibrary(testScheduler) { fixture ->
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.visibility.enter()
                viewModel.visibility.leave()
                advanceUntilIdle()

                fixture.insertWork(path = "/late", title = "Late", kind = MediaKind.MANGA)
                advanceUntilIdle()
                val hidden =
                    viewModel.state.value.content
                        ?.entries
                        .orEmpty()
                        .size

                viewModel.visibility.enter()
                advanceUntilIdle()
                val shown =
                    viewModel.state.value.content
                        ?.entries
                        .orEmpty()
                        .size

                assertEquals(0 to 1, hidden to shown)
            }
        }

    private suspend fun withLibrary(
        testScheduler: TestCoroutineScheduler,
        block: suspend (LibraryFixture) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val dispatcher = StandardTestDispatcher(testScheduler)
            val store = FakePreferenceStore()
            val fixture = LibraryFixture(database = database, dispatcher = dispatcher, store = store)

            block(fixture)
        }
    }

    private class LibraryFixture(
        val database: TachiDatabase,
        val dispatcher: TestDispatcher,
        val store: FakePreferenceStore,
    ) {
        val queries: LibraryQueries = database.libraryQueries
        val preferences =
            Preferences(
                store = store,
                defaults = PreferenceDefaults(isDynamicColorAvailable = false),
            )
        var librarySources: Map<Long, LibrarySource> = emptyMap()
        var downloaded: Map<String, Int> = emptyMap()
        val library =
            LibraryRepository(
                database = database,
                ioDispatcher = dispatcher,
                sourceProvider = { sourceId -> librarySources[sourceId] ?: LibrarySource() },
                downloadedChapters = { key -> downloaded[key.path] ?: 0 },
            )
        val categories = CategoryRepository(database = database, ioDispatcher = dispatcher)
        val downloads = FakeLibraryDownloads(queued = 2)
        val tracking = FakeTrackProgressSync()

        fun viewModel(
            importer: LibraryBackupImporter = LibraryBackupImporter { Result.failure(IllegalStateException("unused")) },
        ): LibraryViewModel =
            LibraryViewModel(
                preferences = preferences,
                library = library,
                categories = categories,
                editing = LibraryEditingRepository(database = database, ioDispatcher = dispatcher),
                importer = importer,
                downloads = downloads,
                updates = FakeLibraryUpdateStarter(),
                links = { null },
                tracking = tracking,
                defaultDispatcher = dispatcher,
            )

        @Suppress("LongParameterList") // Test factory mirrors the work fixture fields used by the scenarios.
        fun insertWork(
            path: String,
            title: String,
            kind: MediaKind,
            author: String? = null,
            artist: String? = null,
            thumbnailUrl: String? = null,
            sourceId: Long = 1L,
            status: Long = 0L,
        ): Long {
            queries.insertWork(
                source_id = sourceId,
                path = path,
                title = title,
                kind = kind.name,
                favorite = true,
                artist = artist,
                author = author,
                description = null,
                status = status,
                thumbnail_url = thumbnailUrl,
                date_added = 0,
                chapter_flags = 0,
                viewer_flags = 0,
            )

            return workId(path = path, sourceId = sourceId)
        }

        fun workId(
            path: String,
            sourceId: Long = 1L,
        ): Long = queries.workByKey(source_id = sourceId, path = path).executeAsOne().id

        fun insertChapter(
            workId: Long,
            path: String,
            read: Boolean,
        ) {
            queries.insertChapter(
                work_id = workId,
                path = path,
                title = path,
                source_order = 0L,
                position = 0L,
                read = read,
                bookmarked = false,
            )
        }

        fun insertTag(
            workId: Long,
            name: String,
        ) {
            queries.insertWorkGenre(work_id = workId, position = 0L, name = name)
        }

        fun insertCustomCover(workId: Long) {
            queries.insertWorkCustomInfo(
                work_id = workId,
                title = null,
                artist = null,
                author = null,
                description = null,
                status = null,
                genres_overridden = 0L,
                cover = byteArrayOf(1, 2, 3),
            )
        }

        fun insertTracking(
            workId: Long,
            syncId: Long,
            status: Long,
        ) {
            queries.insertTracking(
                work_id = workId,
                sync_id = syncId,
                library_id = 10L,
                media_id = 20L,
                tracking_url = "",
                title = "",
                last_chapter_read = 0.0,
                total_chapters = 0L,
                score = 0.0,
                status = status,
                started_reading_date = 0L,
                finished_reading_date = 0L,
                is_private = false,
            )
        }

        fun createCategory(
            name: String,
            kind: MediaKind,
            order: Long,
            mangaSort: Char? = null,
        ): Long {
            queries.insertCategory(
                name = name,
                kind = kind.name,
                sort_order = order,
                flags = 0,
                manga_sort = mangaSort?.toString(),
                parent_name = null,
                tracker_status = 0,
                update_interval = 0,
                date_added = 0,
                date_modified = 0,
            )

            return queries.categoryByNameKind(name = name, kind = kind.name).executeAsOne().id
        }

        fun attach(
            workId: Long,
            categoryId: Long,
            position: Long? = null,
        ) {
            if (position == null) {
                queries.insertWorkCategory(work_id = workId, category_id = categoryId)
            } else {
                queries.insertWorkCategoryWithPosition(
                    work_id = workId,
                    category_id = categoryId,
                    position = position,
                )
            }
        }
    }
}
