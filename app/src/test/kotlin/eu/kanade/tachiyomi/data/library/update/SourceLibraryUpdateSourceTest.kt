package eu.kanade.tachiyomi.data.library.update

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.data.source.UnstoredSourceEntries
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@OptIn(ExperimentalCoroutinesApi::class)
class SourceLibraryUpdateSourceTest {
    private val source = FakeSource()
    private val registry = SourceRegistry().apply { replace(owner = "pkg", sources = listOf(source)) }
    private val updateSource =
        SourceLibraryUpdateSource(
            entries = UnstoredSourceEntries,
            registry = registry,
            localRoots = LocalRoots { emptyList() },
            locks = { null },
            ioDispatcher = UnconfinedTestDispatcher(),
        )
    private val key = WorkKey(sourceId = SOURCE_ID, path = "/manga/1")

    @Test
    fun `reports installed sources by id`() {
        assertTrue(updateSource.isAvailable(SOURCE_ID))
        assertEquals("Fake", updateSource.sourceName(SOURCE_ID))
        assertFalse(updateSource.isAvailable(SOURCE_ID + 1))
        assertTrue(updateSource.isAvailable(LocalSource.ID))
        assertNull(updateSource.sourceName(SOURCE_ID + 1))
    }

    @Test
    fun `details map the source fields and split the legacy genre string`() =
        runTest {
            assertEquals(
                SourceWorkDetails(
                    title = "Title",
                    author = "Author",
                    artist = null,
                    description = "About",
                    genres = listOf("Action", "Drama", "Comedy"),
                    status = SManga.ONGOING,
                    thumbnailUrl = "https://example.org/cover.jpg",
                ),
                updateSource.details(key),
            )
            assertEquals("/manga/1", source.requestedUrls.single())
        }

    @Test
    fun `chapters keep the source order and prefer the text number over the legacy one`() =
        runTest {
            assertEquals(
                listOf(
                    SourceChapter(path = "/c/2", title = "Chapter 2", chapterNumber = 1.1, dateUpload = 20L),
                    SourceChapter(path = "/c/1", title = "Oneshot", chapterNumber = null, scanlator = "A, B"),
                    SourceChapter(path = "/c/0", title = "Prologue", chapterNumber = 0.5),
                ),
                updateSource.chapters(key),
            )
        }

    @Test
    fun `a source that only overrides getMangaUpdate gives its details and chapters`() =
        runTest {
            val updateOnly = UpdateOnlySource()
            val updateOnlySource =
                SourceLibraryUpdateSource(
                    entries = UnstoredSourceEntries,
                    registry = SourceRegistry().apply { replace(owner = "pkg", sources = listOf(updateOnly)) },
                    localRoots = LocalRoots { emptyList() },
                    locks = { null },
                    ioDispatcher = UnconfinedTestDispatcher(testScheduler),
                )
            val updateKey = WorkKey(sourceId = UPDATE_ONLY_ID, path = "/title/uuid")

            assertEquals("Update only", updateOnlySource.details(updateKey).title)
            assertEquals(listOf("/chapter/1"), updateOnlySource.chapters(updateKey).map { chapter -> chapter.path })
            assertEquals(listOf(true to false, false to true), updateOnly.calls)
            assertEquals("Update only", checkNotNull(updateOnlySource.together(updateKey)).details.title)
            assertEquals(true to true, updateOnly.calls.last())
        }

    @Test
    fun `two calls for one work never overlap in a source with its own getMangaUpdate`() =
        runTest {
            val updateOnly = UpdateOnlySource()
            val updateOnlySource =
                SourceLibraryUpdateSource(
                    entries = UnstoredSourceEntries,
                    registry = SourceRegistry().apply { replace(owner = "pkg", sources = listOf(updateOnly)) },
                    localRoots = LocalRoots { emptyList() },
                    locks = { null },
                    ioDispatcher = UnconfinedTestDispatcher(testScheduler),
                )
            val updateKey = WorkKey(sourceId = UPDATE_ONLY_ID, path = "/title/uuid")
            val details = async { updateOnlySource.details(updateKey) }
            val chapters = async { updateOnlySource.chapters(updateKey) }

            assertEquals("Update only", details.await().title)
            assertEquals(1, chapters.await().size)
        }

    @Test
    fun `an extension corrects its chapters before they are stored, as in J2K`() =
        runTest {
            val correcting =
                SourceLibraryUpdateSource(
                    entries = UnstoredSourceEntries,
                    registry = SourceRegistry().apply { replace(owner = "pkg", sources = listOf(PreparingSource())) },
                    localRoots = LocalRoots { emptyList() },
                    locks = { null },
                    ioDispatcher = UnconfinedTestDispatcher(testScheduler),
                )
            val chapter = correcting.chapters(WorkKey(sourceId = PREPARING_ID, path = "/manga/1")).single()

            assertEquals(12.5, chapter.chapterNumber)
        }

    @Test
    fun `a missing source fails the call`() =
        runTest {
            assertThrows<IllegalStateException> { updateSource.chapters(key.copy(sourceId = SOURCE_ID + 1)) }
        }

    @Suppress("DEPRECATION") // The fake fills the legacy fields older extensions still use.
    private class FakeSource : Source {
        val requestedUrls = mutableListOf<String>()

        override val id: Long = SOURCE_ID
        override val name: String = "Fake"
        override val supportsLatest: Boolean = false

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getMangaDetails(manga: SManga): SManga {
            requestedUrls.add(manga.url)

            return SManga.create().also { details ->
                details.url = manga.url
                details.title = " Title "
                details.author = "Author"
                details.artist = " "
                details.description = "About"
                details.genre = "Action, Drama,, Comedy"
                details.status = SManga.ONGOING
                details.thumbnail_url = "https://example.org/cover.jpg"
            }
        }

        override suspend fun getChapterList(manga: SManga): List<SChapter> =
            listOf(
                SChapter.create().also { chapter ->
                    chapter.url = "/c/2"
                    chapter.name = "Chapter 2"
                    chapter.chapter_number = 1.1f
                    chapter.date_upload = 20L
                },
                SChapter.create().also { chapter ->
                    chapter.url = "/c/1"
                    chapter.name = " Oneshot "
                    chapter.scanlator = " "
                    chapter.scanlators = listOf("A", "B")
                },
                SChapter.create().also { chapter ->
                    chapter.url = "/c/0"
                    chapter.name = "Prologue"
                    chapter.number = " 0.5 "
                    chapter.chapter_number = 7f
                },
            )
    }

    // Like MangaDex: getMangaDetails and getChapterList are left to the old parse path, which throws.
    private class UpdateOnlySource : Source {
        val calls = mutableListOf<Pair<Boolean, Boolean>>()
        private var isRunning = false

        override val id: Long = UPDATE_ONLY_ID
        override val name: String = "Update only"
        override val supportsLatest: Boolean = false

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getMangaDetails(manga: SManga): SManga = throw UnsupportedOperationException()

        override suspend fun getChapterList(manga: SManga): List<SChapter> = throw UnsupportedOperationException()

        override suspend fun getMangaUpdate(
            manga: SManga,
            chapters: List<SChapter>,
            fetchDetails: Boolean,
            fetchChapters: Boolean,
        ): SMangaUpdate {
            // Newer extensions refuse a second call for a work while one is running.
            check(!isRunning) { "getMangaUpdate must not be called concurrently for same manga" }

            isRunning = true
            calls += fetchDetails to fetchChapters
            delay(1)
            isRunning = false

            return SMangaUpdate(
                manga = {
                    SManga.create().also { details ->
                        details.url = manga.url
                        details.title = "Update only"
                    }
                },
                chapters = { listOf(SChapter.create().also { chapter -> chapter.url = "/chapter/1" }) },
            )
        }
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION") // Older extensions number their chapters in this hook.
    private class PreparingSource : HttpSource() {
        override val id: Long = PREPARING_ID
        override val name: String = "Preparing"
        override val lang: String = "en"
        override val language: String = "en"
        override val supportsLatest: Boolean = false
        override val baseUrl: String = "https://example.org"

        override suspend fun getChapterList(manga: SManga): List<SChapter> =
            listOf(
                SChapter.create().also { chapter ->
                    chapter.url = "/c/1"
                    chapter.name = "Part one"
                },
            )

        override fun prepareNewChapter(
            chapter: SChapter,
            manga: SManga,
        ) {
            chapter.chapter_number = 12.5f
        }
    }

    private companion object {
        const val PREPARING_ID = 44L
        const val UPDATE_ONLY_ID = 43L
        const val SOURCE_ID = 42L
    }
}
