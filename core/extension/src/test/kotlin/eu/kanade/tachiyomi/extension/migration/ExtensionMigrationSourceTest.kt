package eu.kanade.tachiyomi.extension.migration

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSearchRequest
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("DEPRECATION")
class ExtensionMigrationSourceTest {
    @Test
    fun `search skips the source itself and returns matching source names`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val registry = SourceRegistry()
            val first = FakeSource(id = 1L, name = "First", results = listOf("One Piece"))
            val second = FakeSource(id = 2L, name = "Second", results = listOf("One Piece", "Other"))

            registry.replace("one", listOf(first))
            registry.replace("two", listOf(second))
            val source = ExtensionMigrationSource(registry = registry, ioDispatcher = dispatcher)

            val result =
                source.search(title = " One Piece ", author = "Oda", kind = MediaKind.MANGA, excludedSourceId = 1L)

            assertEquals(listOf("One Piece", "Other"), result.candidates.map { it.title })
            assertEquals(listOf("Second", "Second"), result.candidates.map { it.sourceName })
            assertEquals(listOf("One Piece"), second.queries)
            assertEquals(emptyList<String>(), first.queries)
            assertEquals(0, result.failedSources)
        }

    @Test
    fun `a request searches only the picked sources and lists the installed ones`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val registry = SourceRegistry()
            val first = FakeSource(id = 1L, name = "Beta", results = listOf("One Piece"))
            val second = FakeSource(id = 2L, name = "Alpha", results = listOf("One Piece"))
            val third = FakeSource(id = 3L, name = "Gamma", results = listOf("One Piece"))

            registry.replace("one", listOf(first, second, third))
            val source = ExtensionMigrationSource(registry = registry, ioDispatcher = dispatcher)

            val result =
                source.search(
                    MigrationOnlineSearchRequest(
                        query = "Custom query",
                        author = null,
                        kind = MediaKind.MANGA,
                        excludedSourceId = 1L,
                        sourceIds = listOf(3L, 1L),
                    ),
                )

            assertEquals(listOf("Gamma"), result.candidates.map { it.sourceName })
            assertEquals(listOf("Custom query"), third.queries)
            assertTrue(first.queries.isEmpty())
            assertTrue(second.queries.isEmpty())
            assertEquals(
                listOf("Alpha", "Beta", "Gamma"),
                source.sources(MediaKind.MANGA).map { option -> option.name },
            )
            assertTrue(source.sources(MediaKind.NOVEL).isEmpty())
        }

    @Test
    fun `the own source is searched when it is the only one picked`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val registry = SourceRegistry()
            val own = FakeSource(id = 1L, name = "Own", results = listOf("One Piece"))

            registry.replace("one", listOf(own))
            val source = ExtensionMigrationSource(registry = registry, ioDispatcher = dispatcher)

            val result =
                source.search(
                    MigrationOnlineSearchRequest(
                        query = "One Piece",
                        author = null,
                        kind = MediaKind.MANGA,
                        excludedSourceId = 1L,
                        sourceIds = listOf(1L),
                    ),
                )

            assertEquals(listOf("Own"), result.candidates.map { it.sourceName })
        }

    @Test
    fun `search for novels ignores manga extensions`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val registry = SourceRegistry()
            val manga = FakeSource(id = 1L, name = "Manga", results = listOf("One Piece"))

            registry.replace("manga", listOf(manga))
            val source = ExtensionMigrationSource(registry = registry, ioDispatcher = dispatcher)

            val result =
                source.search(title = "One Piece", author = null, kind = MediaKind.NOVEL, excludedSourceId = 99L)

            assertTrue(result.candidates.isEmpty())
            assertEquals(0, manga.queries.size)
        }

    @Test
    fun `a failing or slow source is counted and does not drop the others`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val registry = SourceRegistry()

            registry.replace("good", listOf(FakeSource(id = 1L, name = "Good", results = listOf("One Piece"))))
            registry.replace("broken", listOf(FakeSource(id = 2L, name = "Broken", failure = IOException("offline"))))
            registry.replace("slow", listOf(FakeSource(id = 3L, name = "Slow", delayMillis = 5_000L)))
            val source =
                ExtensionMigrationSource(
                    registry = registry,
                    ioDispatcher = dispatcher,
                    searchTimeoutMillis = 100L,
                )

            val result =
                source.search(title = "One Piece", author = null, kind = MediaKind.MANGA, excludedSourceId = 99L)

            assertEquals(listOf("Good"), result.candidates.map { candidate -> candidate.sourceName })
            assertEquals(2, result.failedSources)
        }

    @Test
    fun `fetch maps details and chapters and rejects unknown candidates`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val registry = SourceRegistry()
            val manga =
                FakeSource(
                    id = 1L,
                    name = "Source",
                    details =
                        SManga.create().also { details ->
                            details.title = "One Piece"
                            details.author = "Eiichiro Oda"
                            details.artist = "Eiichiro Oda"
                            details.description = "Pirates"
                            details.genre = "Action, Adventure"
                            details.status = SManga.ONGOING
                            details.thumbnail_url = "https://example.org/cover.jpg"
                        },
                    chapters =
                        listOf(
                            SChapter.create().also { chapter ->
                                chapter.url = "/ch/1"
                                chapter.name = "Chapter 1"
                                chapter.date_upload = 700L
                                chapter.chapter_number = 1.1f
                                chapter.scanlator = "Group"
                            },
                            SChapter.create().also { chapter ->
                                chapter.url = "/ch/2"
                                chapter.name = "Chapter 2"
                            },
                            SChapter.create().also { chapter ->
                                chapter.url = " "
                                chapter.name = "Invalid"
                            },
                        ),
                )

            registry.replace("source", listOf(manga))
            val source = ExtensionMigrationSource(registry = registry, ioDispatcher = dispatcher)
            val candidate =
                MigrationOnlineCandidate(
                    key = WorkKey(sourceId = 1L, path = "/manga/onepiece"),
                    sourceName = "Source",
                    title = "One Piece",
                    author = "Eiichiro Oda",
                    kind = MediaKind.MANGA,
                )

            val destination = checkNotNull(source.fetch(candidate))

            assertEquals("One Piece", destination.title)
            assertEquals("Eiichiro Oda", destination.author)
            assertEquals(listOf("Action", "Adventure"), destination.genres)
            assertEquals(listOf("/ch/1", "/ch/2"), destination.chapters.map { chapter -> chapter.path })
            assertEquals(listOf(0L, 1L), destination.chapters.map { chapter -> chapter.sourceOrder })
            assertEquals(listOf("Chapter 1", "Chapter 2"), destination.chapters.map { chapter -> chapter.title })
            assertEquals(listOf(1.1, null), destination.chapters.map { chapter -> chapter.chapterNumber })
            assertEquals(700L, destination.chapters.first().dateUpload)
            assertEquals("Group", destination.chapters.first().scanlator)
            assertNull(source.fetch(candidate.copy(key = WorkKey(sourceId = 9L, path = "/missing"))))
            assertNull(source.fetch(candidate.copy(kind = MediaKind.NOVEL)))
            assertFalse(destination.chapters.any { chapter -> chapter.path == "/missing" })
        }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION", "LongParameterList") // Test double covers the source cases.
    private class FakeSource(
        override val id: Long,
        override val name: String,
        private val results: List<String> = emptyList(),
        private val failure: IOException? = null,
        private val delayMillis: Long = 0L,
        private val details: SManga? = null,
        private val chapters: List<SChapter> = emptyList(),
    ) : Source {
        override val lang: String = "en"
        override val supportsLatest: Boolean = false
        val queries = mutableListOf<String>()

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage {
            queries += query

            failure?.let { error -> throw error }

            if (delayMillis > 0L) delay(delayMillis)

            return MangasPage(
                results.map { title ->
                    SManga.create().also { manga ->
                        manga.url = "/manga/$title"
                        manga.title = title
                        manga.author = "Author"
                    }
                },
                hasNextPage = false,
            )
        }

        override suspend fun getMangaDetails(manga: SManga): SManga = details ?: manga

        override suspend fun getChapterList(manga: SManga): List<SChapter> = chapters
    }
}
