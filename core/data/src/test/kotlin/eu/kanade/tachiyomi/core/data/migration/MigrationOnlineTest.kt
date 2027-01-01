package eu.kanade.tachiyomi.core.data.migration

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineChapter
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineDestination
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSearchResult
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSource
import eu.kanade.tachiyomi.domain.migration.MigrationPlanningResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MigrationOnlineTest {
    private val sourceKey = WorkKey(sourceId = 1L, path = "/source")
    private val onlineKey = WorkKey(sourceId = 2L, path = "/online")
    private val existingKey = WorkKey(sourceId = 4L, path = "/existing")

    @Test
    fun `online candidates list every result of the kind with the best title first`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val first = onlineCandidate(key = onlineKey, sourceName = "Source Two")
            val second = onlineCandidate(key = WorkKey(3L, "/second"), sourceName = "Source Three")
            val existing = onlineCandidate(key = existingKey, sourceName = "Existing")
            val otherKind =
                onlineCandidate(key = WorkKey(5L, "/novel"), sourceName = "Novel").copy(kind = MediaKind.NOVEL)
            val unrelated = onlineCandidate(key = WorkKey(6L, "/x"), sourceName = "Far").copy(title = "Different")
            val online =
                FakeOnlineSource(
                    searchResult =
                        MigrationOnlineSearchResult(
                            candidates = listOf(second, first, existing, otherKind, unrelated),
                            failedSources = 2,
                        ),
                )

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                LibraryRepository(database, dispatcher).restore(seedState())
                val repository = MigrationRepository(database, dispatcher, online)

                val candidates = checkNotNull(repository.onlineCandidates(sourceKey))

                assertEquals(
                    listOf(onlineKey, second.key, existingKey, unrelated.key),
                    candidates.candidates.map { scored -> scored.candidate.key },
                )
                assertEquals(
                    listOf("Source Two", "Source Three", "Existing", "Far"),
                    candidates.candidates.map { scored -> scored.candidate.sourceName },
                )
                assertEquals(2, candidates.failedSources)
                assertEquals("Obra", online.lastTitle)
                assertEquals("Ana", online.lastAuthor)
                assertEquals(MediaKind.MANGA, online.lastKind)
                assertEquals(1L, online.lastExcludedSourceId)
            }
        }

    @Test
    fun `the results of the own source come first`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val moved = onlineCandidate(key = WorkKey(1L, "/moved"), sourceName = "Own").copy(title = "Obra nova")
            val other = onlineCandidate(key = onlineKey, sourceName = "Source Two")
            val online =
                FakeOnlineSource(
                    searchResult = MigrationOnlineSearchResult(candidates = listOf(other, moved), failedSources = 0),
                )

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                LibraryRepository(database, dispatcher).restore(seedState())
                val candidates =
                    checkNotNull(MigrationRepository(database, dispatcher, online).onlineCandidates(sourceKey))

                assertEquals(
                    listOf(moved.key, onlineKey),
                    candidates.candidates.map { scored -> scored.candidate.key },
                )
            }
        }

    @Test
    fun `preparing an online destination stores it and migration merges progress into it`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val candidate = onlineCandidate(key = onlineKey, sourceName = "Source Two")
            val online = FakeOnlineSource(destination = onlineDestination())

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)

                library.restore(seedState())
                val repository = MigrationRepository(database, dispatcher, online)

                assertEquals(
                    MigrationDestinationPrepareOutcome.Ready,
                    repository.prepareOnlineDestination(candidate),
                )
                assertPreparedDestination(library = library, key = onlineKey)

                val planned =
                    repository.plan(
                        source = sourceKey,
                        destination = onlineKey,
                        mode = MigrationMode.COPY,
                        now = 900L,
                    )
                val plan = assertInstanceOf(MigrationPlanOutcome.Planned::class.java, planned).plan
                val chapter = plan.chapters.single { write -> write.path == "/ch1" }

                assertTrue(chapter.isRead)
                assertEquals(ReadingPosition.Page(5L), chapter.position)
                assertTrue(repository.apply(plan).isSuccess)
                assertAppliedDestination(library = library, key = onlineKey, source = sourceKey)
            }
        }

    @Test
    fun `preparing a stored destination keeps genres the source left out and takes the chapter memo`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val candidate = onlineCandidate(key = onlineKey, sourceName = "Source Two")
            val first = onlineDestination()
            val memo = """{"id":1}"""
            val second =
                first.copy(genres = emptyList(), chapters = first.chapters.map { chapter -> chapter.copy(memo = memo) })

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)

                library.restore(seedState())

                for (destination in listOf(first, second)) {
                    val online = FakeOnlineSource(destination = destination)

                    MigrationRepository(database, dispatcher, online).prepareOnlineDestination(candidate)
                }

                val prepared = library.fullSnapshot().works.single { work -> work.work.key == onlineKey }
                val workId =
                    database.libraryQueries
                        .workByKey(onlineKey.sourceId, onlineKey.path)
                        .executeAsOne()
                        .id

                assertEquals(listOf("Action", "Drama"), prepared.metadata.genres)
                assertEquals(
                    memo,
                    database.libraryQueries
                        .chapterByKey(workId, "/ch1")
                        .executeAsOne()
                        .memo,
                )
            }
        }

    @Test
    fun `a failed fetch leaves the library unchanged`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val candidate = onlineCandidate(key = onlineKey, sourceName = "Source Two")

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)

                library.restore(seedState())
                val repository = MigrationRepository(database, dispatcher, FakeOnlineSource(destination = null))

                assertEquals(
                    MigrationDestinationPrepareOutcome.Failed,
                    repository.prepareOnlineDestination(candidate),
                )
                assertNull(library.fullSnapshot().works.firstOrNull { work -> work.work.key == onlineKey })
                assertEquals(2, library.fullSnapshot().works.size)
            }
        }

    @Test
    fun `a stored destination of another kind is not overwritten`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val candidate = onlineCandidate(key = onlineKey, sourceName = "Source Two")
            val online = FakeOnlineSource(destination = onlineDestination())

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val state =
                    seedState().let { seed ->
                        seed.copy(
                            works =
                                seed.works +
                                    WorkRecord(
                                        work =
                                            Work(
                                                key = onlineKey,
                                                title = "Novel",
                                                kind = MediaKind.NOVEL,
                                                isFavorite = true,
                                            ),
                                    ),
                        )
                    }

                library.restore(state)
                val repository = MigrationRepository(database, dispatcher, online)

                assertEquals(
                    MigrationDestinationPrepareOutcome.Failed,
                    repository.prepareOnlineDestination(candidate),
                )
                val stored = library.fullSnapshot().works.single { work -> work.work.key == onlineKey }

                assertEquals(MediaKind.NOVEL, stored.work.kind)
            }
        }

    @Test
    fun `plan rejects an online destination of another kind after it is imported`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val candidate = onlineCandidate(key = onlineKey, sourceName = "Source Two")
            val online = FakeOnlineSource(destination = onlineDestination())

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)

                library.restore(seedState())
                val repository = MigrationRepository(database, dispatcher, online)
                val novelCandidate = candidate.copy(kind = MediaKind.NOVEL)

                assertEquals(
                    MigrationDestinationPrepareOutcome.Ready,
                    repository.prepareOnlineDestination(novelCandidate),
                )
                val outcome =
                    repository.plan(
                        source = sourceKey,
                        destination = onlineKey,
                        mode = MigrationMode.MOVE,
                        now = 900L,
                    )

                assertInstanceOf(
                    MigrationPlanningResult.Rejection.FormatMismatch::class.java,
                    assertInstanceOf(MigrationPlanOutcome.Rejected::class.java, outcome).reason,
                )
            }
        }

    private fun onlineDestination(): MigrationOnlineDestination =
        MigrationOnlineDestination(
            title = "Obra Online",
            author = "Ana",
            artist = "Ana Art",
            description = "Sinopse",
            status = 3,
            thumbnailUrl = "https://example.org/cover.jpg",
            genres = listOf("Action", "Drama"),
            chapters =
                listOf(
                    MigrationOnlineChapter(
                        path = "/ch2",
                        title = "Chapter 2",
                        sourceOrder = 0L,
                        dateUpload = 700L,
                        scanlator = "Group",
                    ),
                    MigrationOnlineChapter(path = "/ch1", title = "Chapter 1", sourceOrder = 1L),
                ),
        )

    private suspend fun assertPreparedDestination(
        library: LibraryRepository,
        key: WorkKey,
    ) {
        val prepared = library.fullSnapshot().works.single { work -> work.work.key == key }

        assertFalse(prepared.work.isFavorite)
        assertEquals("Obra Online", prepared.work.title)
        assertEquals("Ana Art", prepared.metadata.artist)
        assertEquals("Sinopse", prepared.metadata.description)
        assertEquals(3, prepared.metadata.status)
        assertEquals("https://example.org/cover.jpg", prepared.metadata.thumbnailUrl)
        assertEquals(listOf("Action", "Drama"), prepared.metadata.genres)
        assertEquals(listOf("/ch2", "/ch1"), prepared.chapters.map { chapter -> chapter.path })
        assertEquals(listOf(2.0, 1.0), prepared.chapters.map { chapter -> chapter.chapterNumber })
        assertEquals(listOf(700L, 0L), prepared.chapters.map { chapter -> chapter.dateUpload })
        assertEquals("Group", prepared.chapters.first().scanlator)
    }

    private suspend fun assertAppliedDestination(
        library: LibraryRepository,
        key: WorkKey,
        source: WorkKey,
    ) {
        val snapshot = library.fullSnapshot()
        val applied = snapshot.works.single { work -> work.work.key == key }
        val sourceWork = snapshot.works.single { work -> work.work.key == source }

        assertTrue(applied.work.isFavorite)
        assertTrue(sourceWork.work.isFavorite)
        assertEquals(900L, applied.metadata.dateAdded)
        assertEquals("Ana Art", applied.metadata.artist)
        assertEquals(listOf("Action", "Drama"), applied.metadata.genres)
        assertTrue(applied.chapters.single { chapterRow -> chapterRow.path == "/ch1" }.isRead)
        assertEquals(
            ReadingPosition.Page(5L),
            applied.chapters.single { chapterRow -> chapterRow.path == "/ch1" }.position,
        )
        assertFalse(applied.chapters.single { chapterRow -> chapterRow.path == "/ch2" }.isRead)
        assertEquals(HistoryRecord("/ch1", lastRead = 300, readDuration = 60), applied.history.single())
    }

    private fun seedState(): LibraryState =
        LibraryState(
            works =
                listOf(
                    WorkRecord(
                        work = Work(key = sourceKey, title = "Obra", kind = MediaKind.MANGA, isFavorite = true),
                        metadata = WorkMetadata(author = "Ana", dateAdded = 42L),
                        chapters =
                            listOf(
                                Chapter(
                                    path = "/s1",
                                    title = "Chapter 1",
                                    sourceOrder = 1L,
                                    position = ReadingPosition.Page(5L),
                                    isRead = true,
                                    isBookmarked = false,
                                ),
                            ),
                        history = listOf(HistoryRecord("/s1", lastRead = 300, readDuration = 60)),
                    ),
                    WorkRecord(
                        work = Work(key = existingKey, title = "Obra", kind = MediaKind.MANGA, isFavorite = true),
                        metadata = WorkMetadata(author = "Ana"),
                    ),
                ),
        )

    private fun onlineCandidate(
        key: WorkKey,
        sourceName: String,
    ): MigrationOnlineCandidate =
        MigrationOnlineCandidate(
            key = key,
            sourceName = sourceName,
            title = "Obra",
            author = "Ana",
            kind = MediaKind.MANGA,
        )

    private class FakeOnlineSource(
        private val searchResult: MigrationOnlineSearchResult =
            MigrationOnlineSearchResult(candidates = emptyList(), failedSources = 0),
        private val destination: MigrationOnlineDestination? = null,
    ) : MigrationOnlineSource {
        var lastTitle: String? = null
        var lastAuthor: String? = null
        var lastKind: MediaKind? = null
        var lastExcludedSourceId: Long? = null

        override suspend fun search(
            title: String,
            author: String?,
            kind: MediaKind,
            excludedSourceId: Long,
        ): MigrationOnlineSearchResult {
            lastTitle = title
            lastAuthor = author
            lastKind = kind
            lastExcludedSourceId = excludedSourceId

            return searchResult
        }

        override suspend fun fetch(candidate: MigrationOnlineCandidate): MigrationOnlineDestination? = destination
    }
}
