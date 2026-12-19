package eu.kanade.tachiyomi.core.data.migration

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.migration.MigrationBatchFixture.candidate
import eu.kanade.tachiyomi.core.data.migration.MigrationBatchFixture.destination
import eu.kanade.tachiyomi.core.data.migration.MigrationBatchFixture.frieren
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationSourceOption
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MigrationAutoMatchTest {
    private val onThree = candidate(sourceId = 3L, path = "/f3", title = "Frieren")
    private val onTwo = candidate(sourceId = 2L, path = "/f2", title = "Frieren")
    private val unrelated = candidate(sourceId = 2L, path = "/x", title = "Completely different")

    @Test
    fun `first source takes the best match of the first picked source and writes only it`() =
        runTest {
            val online =
                ScriptedOnlineSource(
                    results = mapOf("Frieren" to listOf(onTwo, unrelated, onThree)),
                    destinations = mapOf("/f3" to destination("f3", chapters = 2), "/f2" to destination("f2", 5)),
                )

            withRepository(testScheduler, online) { repository, library ->
                val match = repository.autoMatch(frieren, MigrationSearchOptions(sourceIds = listOf(3L, 2L)))
                val found = assertInstanceOf(MigrationAutoMatch.Found::class.java, match)
                val stored = library.fullSnapshot().works.map { record -> record.work.key }

                assertEquals(onThree.key, found.destination.key)
                assertEquals(2, found.chapterCount)
                assertEquals(setOf(onThree.key, onTwo.key), found.alternatives.map { it.key }.toSet())
                assertEquals(listOf("/f3"), online.fetched)
                assertEquals(listOf(3L, 2L), online.requests.single().sourceIds)
                assertEquals(1L, online.requests.single().excludedSourceId)
                assertEquals(true, onThree.key in stored)
                assertFalse(onTwo.key in stored)
                val imported = library.fullSnapshot().works.single { record -> record.work.key == onThree.key }

                assertFalse(imported.work.isFavorite)
            }
        }

    @Test
    fun `first source moves on when a destination fails to load or has no chapters`() =
        runTest {
            val online =
                ScriptedOnlineSource(
                    results = mapOf("Frieren" to listOf(onThree, onTwo)),
                    destinations = mapOf("/f3" to destination("f3", chapters = 0), "/f2" to destination("f2", 4)),
                )

            withRepository(testScheduler, online) { repository, _ ->
                val match = repository.autoMatch(frieren, MigrationSearchOptions(sourceIds = listOf(3L, 2L)))

                assertEquals(onTwo.key, assertInstanceOf(MigrationAutoMatch.Found::class.java, match).destination.key)
                assertEquals(listOf("/f3", "/f2"), online.fetched)
            }
        }

    @Test
    fun `most chapters loads every source and keeps the longest`() =
        runTest {
            val online =
                ScriptedOnlineSource(
                    results = mapOf("Frieren" to listOf(onThree, onTwo)),
                    destinations = mapOf("/f3" to destination("f3", chapters = 2), "/f2" to destination("f2", 5)),
                )

            withRepository(testScheduler, online) { repository, library ->
                val match = repository.autoMatch(frieren, MigrationSearchOptions(isMostChapters = true))
                val found = assertInstanceOf(MigrationAutoMatch.Found::class.java, match)
                val stored = library.fullSnapshot().works.map { record -> record.work.key }

                assertEquals(onTwo.key, found.destination.key)
                assertEquals(5, found.chapterCount)
                assertEquals(setOf("/f3", "/f2"), online.fetched.toSet())
                assertFalse(onThree.key in stored)
            }
        }

    @Test
    fun `a manual query replaces the title`() =
        runTest {
            val manual = candidate(sourceId = 2L, path = "/sousou", title = "Sousou no Frieren")
            val online =
                ScriptedOnlineSource(
                    results = mapOf("Sousou no Frieren" to listOf(manual)),
                    destinations = mapOf("/sousou" to destination("sousou", chapters = 3)),
                )

            withRepository(testScheduler, online) { repository, _ ->
                val match = repository.autoMatch(frieren, MigrationSearchOptions(query = " Sousou no Frieren "))

                assertEquals(manual.key, assertInstanceOf(MigrationAutoMatch.Found::class.java, match).destination.key)
                assertEquals("Sousou no Frieren", online.requests.single().query)
            }
        }

    @Test
    fun `nothing found keeps the alternatives and failed sources and an unknown work is missing`() =
        runTest {
            val online = ScriptedOnlineSource(results = mapOf("Frieren" to listOf(onTwo)), failedSources = 2)

            withRepository(testScheduler, online) { repository, _ ->
                val match = repository.autoMatch(frieren, MigrationSearchOptions())
                val notFound = assertInstanceOf(MigrationAutoMatch.NotFound::class.java, match)

                assertEquals(listOf(onTwo.key), notFound.alternatives.map { it.key })
                assertEquals(2, notFound.failedSources)
                assertEquals(
                    MigrationAutoMatch.Missing,
                    repository.autoMatch(WorkKey(1L, "/unknown"), MigrationSearchOptions()),
                )
            }
        }

    @Test
    fun `describe and sources read the library and the installed sources`() =
        runTest {
            val options = listOf(MigrationSourceOption(id = 1L, name = "MangaDex", language = "en"))

            withRepository(testScheduler, ScriptedOnlineSource(options = options)) { repository, _ ->
                val summary = checkNotNull(repository.describe(frieren))

                assertEquals("Frieren", summary.title)
                assertEquals("Yamada", summary.author)
                assertEquals(MediaKind.MANGA, summary.kind)
                assertEquals(2, summary.chapterCount)
                assertEquals("MangaDex", summary.sourceName)
                assertEquals(options, repository.sources(MediaKind.MANGA))
                assertNull(repository.describe(WorkKey(9L, "/none")))
            }
        }

    private suspend fun withRepository(
        scheduler: TestCoroutineScheduler,
        online: ScriptedOnlineSource,
        block: suspend (MigrationRepository, LibraryRepository) -> Unit,
    ) {
        val dispatcher = StandardTestDispatcher(scheduler)

        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val library = LibraryRepository(database, dispatcher)

            library.restore(MigrationBatchFixture.library())
            block(MigrationRepository(database = database, ioDispatcher = dispatcher, onlineSource = online), library)
        }
    }
}
