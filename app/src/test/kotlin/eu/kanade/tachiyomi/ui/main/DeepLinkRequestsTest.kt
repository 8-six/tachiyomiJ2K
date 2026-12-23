package eu.kanade.tachiyomi.ui.main

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.shortcut.ShortcutTarget
import eu.kanade.tachiyomi.data.shortcut.deepLink
import eu.kanade.tachiyomi.domain.chapter.ChapterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.ui.navigation.EntryRoute
import eu.kanade.tachiyomi.ui.navigation.MangaReaderRoute
import eu.kanade.tachiyomi.ui.navigation.NovelReaderRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DeepLinkRequestsTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val dispatcher = UnconfinedTestDispatcher()
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)
    private val database = TachiDatabase(driver)
    private val library = LibraryRepository(database, dispatcher)
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("deep-link-requests-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )
    private val requests =
        DeepLinkRequests(
            preferences = preferences,
            sources = SourceRegistry(),
            nextChapters = NextChapterRoutes(library = library, preferences = preferences),
        )
    private val key = WorkKey(sourceId = 7L, path = "/work")
    private val details = EntryRoute(sourceId = 7L, path = "/work")
    private val shortcut = ShortcutTarget.Work(key = key, title = "Work", usedAt = 1L).deepLink()

    @After
    fun closeDriver() {
        driver.close()
    }

    @Test
    fun `a new chapter notification opens that chapter, even with chapter shortcuts off`() =
        runTest(dispatcher) {
            seed(chapter("/c2", sourceOrder = 0), chapter("/c1", sourceOrder = 1))
            preferences.openChapterInShortcuts().set(false)

            val tapped =
                DeepLinkIntent(action = SHORTCUT_MANGA, sourceId = 7L, entryPath = "/work", chapterPath = "/c2")

            assertEquals(
                MainRequest(
                    MainDestination.LIBRARY,
                    listOf(details, MangaReaderRoute(sourceId = 7L, path = "/work", chapterPath = "/c2")),
                ),
                requests.resolve(tapped),
            )
        }

    @Test
    fun `a series shortcut opens the next unread chapter above the details`() =
        runTest(dispatcher) {
            seed(
                chapter("/c3", sourceOrder = 0),
                chapter("/c2", sourceOrder = 1),
                chapter("/c1", sourceOrder = 2, isRead = true),
            )

            assertEquals(
                MainRequest(
                    MainDestination.LIBRARY,
                    listOf(details, MangaReaderRoute(sourceId = 7L, path = "/work", chapterPath = "/c2")),
                ),
                requests.resolve(shortcut),
            )
        }

    @Test
    fun `a novel opens in the novel reader`() =
        runTest(dispatcher) {
            seed(chapter("/c1", sourceOrder = 0), kind = MediaKind.NOVEL)

            assertEquals(
                NovelReaderRoute(sourceId = 7L, path = "/work", chapterPath = "/c1"),
                requests.resolve(shortcut)?.run { routes.last() },
            )
        }

    @Test
    fun `the global sort and the work's own sort choose the reading order`() =
        runTest(dispatcher) {
            seed(chapter("/late", sourceOrder = 0, number = 1.0), chapter("/early", sourceOrder = 1, number = 2.0))
            preferences.sortChapterOrder().set(ChapterSortOrder.NUMBER.flag)

            assertEquals("/late", openedChapter())

            val defaults = ChapterListSettings(sort = ChapterSortOrder.NUMBER)
            val bySource =
                ChapterFlags
                    .withSort(flags = 0, sort = ChapterSortOrder.SOURCE, isDescending = true, defaults = defaults)

            LibraryEditingRepository(database, dispatcher).chapterSettings.setChapterFlags(key = key, flags = bySource)

            assertEquals("/early", openedChapter())
        }

    @Test
    fun `the details open when every chapter is read, the work is gone or the setting is off`() =
        runTest(dispatcher) {
            val detailsOnly = MainRequest(MainDestination.LIBRARY, listOf(details))

            assertEquals(detailsOnly, requests.resolve(shortcut))

            seed(chapter("/c1", sourceOrder = 0, isRead = true))

            assertEquals(detailsOnly, requests.resolve(shortcut))

            preferences.openChapterInShortcuts().set(false)
            seed(chapter("/c2", sourceOrder = 0))

            assertEquals(detailsOnly, requests.resolve(shortcut))
        }

    @Test
    fun `only j2k's series shortcut opens a chapter, other links keep their screen`() =
        runTest(dispatcher) {
            seed(chapter("/c1", sourceOrder = 0))

            assertEquals(
                MainRequest(MainDestination.LIBRARY, listOf(details)),
                requests.resolve(shortcut.copy(action = SHORTCUT_MANGA)),
            )
            assertEquals(MainRequest(MainDestination.UPDATES), requests.resolve(DeepLinkIntent(ACTION_OPEN_UPDATES)))
            assertEquals(null, requests.resolve(DeepLinkIntent(SHORTCUT_MANGA_BACK, sourceId = 7L)))
        }

    @Test
    fun `both repository links name the repository to add`() {
        val links = listOf("mihon://extension-store", "tachiyomi://add-repo")

        for (link in links) {
            val address = Uri.parse("$link?url=https%3A%2F%2Fexample.org%2Findex.min.json")

            assertEquals(
                "https://example.org/index.min.json",
                Intent(Intent.ACTION_VIEW, address).toDeepLinkIntent().repoUrl,
            )
        }
    }

    @Test
    fun `an opened cubari link is offered to the extensions, a repository link is not`() {
        val chapter = "https://cubari.moe/read/gist/abc/1/1/"
        val repository = "tachiyomi://add-repo?url=https%3A%2F%2Fexample.org"

        assertEquals(chapter, Intent(Intent.ACTION_VIEW, Uri.parse(chapter)).toDeepLinkIntent().textForExtensions())
        assertEquals(null, Intent(Intent.ACTION_VIEW, Uri.parse(repository)).toDeepLinkIntent().textForExtensions())
    }

    @Test
    fun `a shortcut intent reads back as the link it was made from`() {
        val source = ShortcutTarget.Source(sourceId = 3L, name = "Source", usedAt = 1L).deepLink()

        assertEquals(shortcut, shortcut.toShortcutIntent(application).toDeepLinkIntent())
        assertEquals(source, source.toShortcutIntent(application).toDeepLinkIntent())
    }

    private suspend fun openedChapter(): String? =
        (requests.resolve(shortcut)?.run { routes.last() } as? MangaReaderRoute)?.chapterPath

    private suspend fun seed(
        vararg chapters: Chapter,
        kind: MediaKind = MediaKind.MANGA,
    ) {
        library.restoreMissing(
            listOf(
                WorkChapters(
                    work = Work(key = key, title = "Work", kind = kind, isFavorite = true),
                    chapters = chapters.toList(),
                ),
            ),
        )
    }

    private fun chapter(
        path: String,
        sourceOrder: Long,
        number: Double? = null,
        isRead: Boolean = false,
    ) = Chapter(
        path = path,
        title = path,
        sourceOrder = sourceOrder,
        position = ReadingPosition.Page(0),
        isRead = isRead,
        isBookmarked = false,
        chapterNumber = number,
    )
}
