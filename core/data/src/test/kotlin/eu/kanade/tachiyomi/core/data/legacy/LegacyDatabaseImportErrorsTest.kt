package eu.kanade.tachiyomi.core.data.legacy

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.FailingDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager

@OptIn(ExperimentalCoroutinesApi::class)
class LegacyDatabaseImportErrorsTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `absent legacy database reports absent check and typed import failure without target writes`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val missing = directory.resolve("tachiyomi.db")

            assertTypedFailure(
                dispatcher = dispatcher,
                source = JdbcLegacyDatabaseSource(missing),
                expectedCheck = LegacyImportCheck.Absent,
                expectedImport = LegacyImportError.Io("tachiyomi.db was not found"),
            )
        }

    @Test
    fun `locked legacy database returns typed Locked error and leaves target unchanged`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 29).use { fixture ->
                fixture.insert("mangas", "_id" to 1L, "source" to 1L, "url" to "/w1", "title" to "Work")
            }

            val writer = DriverManager.getConnection("jdbc:sqlite:${legacyFile.toAbsolutePath()}")

            try {
                writer.createStatement().use { statement -> statement.execute("BEGIN EXCLUSIVE") }
                assertTypedFailure(
                    dispatcher = StandardTestDispatcher(testScheduler),
                    source = JdbcLegacyDatabaseSource(legacyFile, isImmutable = false),
                    expectedCheck = LegacyImportCheck.Failed(LegacyImportError.Locked),
                    expectedImport = LegacyImportError.Locked,
                )
            } finally {
                writer.createStatement().use { statement -> statement.execute("ROLLBACK") }
                writer.close()
            }
        }

    @Test
    fun `corrupt legacy file returns typed Corrupt error and keeps file bytes unchanged`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")
            val original = "not a sqlite database".toByteArray()

            Files.write(legacyFile, original)
            assertTypedFailure(
                dispatcher = StandardTestDispatcher(testScheduler),
                source = JdbcLegacyDatabaseSource(legacyFile),
                expectedCheck = LegacyImportCheck.Failed(LegacyImportError.Corrupt),
                expectedImport = LegacyImportError.Corrupt,
            )
            assertEquals(original.toList(), Files.readAllBytes(legacyFile).toList())
        }

    @Test
    fun `unsupported legacy versions return typed UnsupportedVersion without target writes`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            for (version in listOf(28, 31)) {
                val legacyFile = directory.resolve("tachiyomi-$version.db")
                val hashBefore: String

                LegacyDatabaseFixture.create(file = legacyFile, version = version).use { fixture ->
                    fixture.insert("mangas", "_id" to 1L, "source" to 1L, "url" to "/w1", "title" to "Work")
                    hashBefore = sha256(legacyFile)
                }

                assertTypedFailure(
                    dispatcher = dispatcher,
                    source = JdbcLegacyDatabaseSource(legacyFile),
                    expectedCheck = LegacyImportCheck.Failed(LegacyImportError.UnsupportedVersion(version)),
                    expectedImport = LegacyImportError.UnsupportedVersion(version),
                )
                assertEquals(hashBefore, sha256(legacyFile))
            }
        }

    @Test
    fun `missing tables and columns return typed MissingSchema without target writes`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val missingTableFile = directory.resolve("missing-table.db")

            LegacyDatabaseFixture.create(file = missingTableFile, version = 30).use { fixture ->
                fixture.insert("mangas", "_id" to 1L, "source" to 1L, "url" to "/w1", "title" to "Work")
                fixture.execute("DROP TABLE chapters")
            }

            assertTypedFailure(
                dispatcher = dispatcher,
                source = JdbcLegacyDatabaseSource(missingTableFile),
                expectedCheck = LegacyImportCheck.Failed(LegacyImportError.MissingSchema(listOf("chapters"))),
                expectedImport = LegacyImportError.MissingSchema(listOf("chapters")),
            )
            val missingColumnFile = directory.resolve("missing-column.db")

            LegacyDatabaseFixture.create(file = missingColumnFile, version = 29).use { fixture ->
                fixture.insert("mangas", "_id" to 1L, "source" to 1L, "url" to "/w1", "title" to "Work")
                fixture.execute("ALTER TABLE mangas DROP COLUMN hideTitle")
                fixture.execute("ALTER TABLE categories DROP COLUMN manga_order")
            }

            val missingColumns = listOf("mangas.hideTitle", "categories.manga_order")

            assertTypedFailure(
                dispatcher = dispatcher,
                source = JdbcLegacyDatabaseSource(missingColumnFile),
                expectedCheck = LegacyImportCheck.Failed(LegacyImportError.MissingSchema(missingColumns)),
                expectedImport = LegacyImportError.MissingSchema(missingColumns),
            )
            val missingMetadataFile = directory.resolve("missing-metadata-column.db")

            LegacyDatabaseFixture.create(file = missingMetadataFile, version = 30).use { fixture ->
                fixture.insert("mangas", "_id" to 1L, "source" to 1L, "url" to "/w1", "title" to "Work")
                fixture.createSearchMetadata()
                fixture.execute("ALTER TABLE search_metadata DROP COLUMN uploader")
            }

            assertTypedFailure(
                dispatcher = dispatcher,
                source = JdbcLegacyDatabaseSource(missingMetadataFile),
                expectedCheck =
                    LegacyImportCheck.Failed(
                        LegacyImportError.MissingSchema(listOf("search_metadata.uploader")),
                    ),
                expectedImport = LegacyImportError.MissingSchema(listOf("search_metadata.uploader")),
            )
        }

    @Test
    fun `invalid column value returns typed InvalidData without target writes`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture ->
                fixture.insert(
                    "mangas",
                    "_id" to 1L,
                    "source" to 1L,
                    "url" to "/w1",
                    "title" to byteArrayOf(1, 2, 3),
                    "content_type" to 0,
                )
            }

            val expected = LegacyImportError.InvalidData("mangas.title must be text")

            assertTypedFailure(
                dispatcher = StandardTestDispatcher(testScheduler),
                source = JdbcLegacyDatabaseSource(legacyFile),
                expectedCheck = LegacyImportCheck.Available(version = 30, works = 1, categories = 0),
                expectedImport = expected,
            )
        }

    @Test
    fun `target write failure rolls back restore and search metadata at every statement`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture ->
                seedAtomicityFixture(fixture)
            }

            val dispatcher = StandardTestDispatcher(testScheduler)
            val source = JdbcLegacyDatabaseSource(legacyFile)
            val totalWrites =
                countTargetWrites(
                    dispatcher = dispatcher,
                    source = source,
                )

            assertTrue(totalWrites > 1)

            for (statement in 1..totalWrites) {
                assertTargetRollback(
                    dispatcher = dispatcher,
                    source = source,
                    statement = statement,
                )
            }
        }

    @Test
    fun `existing target work with another kind is reported as conflict and drops search metadata`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")
            val key = WorkKey(sourceId = 1L, path = "/w1")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture ->
                fixture.insert("mangas", "_id" to 1L, "source" to 1L, "url" to "/w1", "title" to "Backup")
                fixture.createSearchMetadata()
                fixture.insert(
                    "search_metadata",
                    "manga_id" to 1L,
                    "uploader" to "u",
                    "extra" to "{}",
                    "extra_version" to 1,
                )
            }

            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val local =
                    WorkRecord(
                        work = Work(key = key, title = "Local", kind = MediaKind.NOVEL, isFavorite = true),
                        metadata = WorkMetadata(author = "Local"),
                    )

                library.restore(LibraryState(works = listOf(local)))
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)
                val imported = legacy.importLibrary() as LegacyImportResult.Imported
                val snapshot = library.fullSnapshot()

                assertEquals(0, imported.report.works)
                assertEquals(0, imported.report.searchMetadata)
                assertEquals(1, imported.report.ignored.size)
                assertEquals(
                    "existing kind NOVEL differs from legacy kind MANGA",
                    imported.report.ignored
                        .single()
                        .reason,
                )
                assertEquals(
                    "Local",
                    snapshot.works
                        .single()
                        .work
                        .title,
                )
                assertEquals(
                    MediaKind.NOVEL,
                    snapshot.works
                        .single()
                        .work
                        .kind,
                )
                assertTrue(
                    database.libraryQueries
                        .searchMetadataAll()
                        .executeAsList()
                        .isEmpty(),
                )
            }
        }

    private suspend fun assertTypedFailure(
        dispatcher: TestDispatcher,
        source: LegacyDatabaseSource,
        expectedCheck: LegacyImportCheck,
        expectedImport: LegacyImportError,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
            FailingDriver(delegate).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)

                seedTarget(library)
                val before = library.fullSnapshot()

                driver.disableFailure()
                val legacy = LegacyDatabaseImport(source = source, library = library, ioDispatcher = dispatcher)

                assertEquals(expectedCheck, legacy.check())
                assertEquals(LegacyImportResult.Failed(expectedImport), legacy.importLibrary())
                assertEquals(0, driver.writes)
                assertEquals(before, library.fullSnapshot())
            }
        }
    }

    private suspend fun countTargetWrites(
        dispatcher: TestDispatcher,
        source: LegacyDatabaseSource,
    ): Int {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
            FailingDriver(delegate).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)

                seedTarget(library)
                driver.disableFailure()
                val legacy = LegacyDatabaseImport(source = source, library = library, ioDispatcher = dispatcher)
                val result = legacy.importLibrary()

                assertInstanceOf(LegacyImportResult.Imported::class.java, result)

                return driver.writes
            }
        }
    }

    private suspend fun assertTargetRollback(
        dispatcher: TestDispatcher,
        source: LegacyDatabaseSource,
        statement: Int,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
            FailingDriver(delegate).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)

                seedTarget(library)
                driver.disableFailure()
                val before = library.fullSnapshot()
                val legacy = LegacyDatabaseImport(source = source, library = library, ioDispatcher = dispatcher)

                driver.failAt(statement)
                val result = legacy.importLibrary()
                val failed = assertInstanceOf(LegacyImportResult.Failed::class.java, result)
                val error = assertInstanceOf(LegacyImportError.Io::class.java, failed.error)

                assertTrue(error.reason.contains("Could not write tachi.db"), "statement $statement")

                driver.disableFailure()
                assertEquals(before, library.fullSnapshot(), "statement $statement left target data")
                assertTrue(
                    database.libraryQueries
                        .searchMetadataAll()
                        .executeAsList()
                        .isEmpty(),
                    "statement $statement left search metadata",
                )
            }
        }
    }

    private fun seedAtomicityFixture(fixture: LegacyDatabaseFixture) {
        fixture.insert("categories", "_id" to 1L, "name" to "Cat")
        fixture.insert("mangas", "_id" to 1L, "source" to 1L, "url" to "/w1", "title" to "Work 1")
        fixture.insert("mangas", "_id" to 2L, "source" to 1L, "url" to "/w2", "title" to "Work 2")
        fixture.insert(
            "chapters",
            "_id" to 1L,
            "manga_id" to 1L,
            "url" to "/c1",
            "name" to "C1",
            "last_page_read" to 1,
        )
        fixture.insert("mangas_categories", "_id" to 1L, "manga_id" to 1L, "category_id" to 1L)
        fixture.insert(
            "history",
            "history_id" to 1L,
            "history_chapter_id" to 1L,
            "history_last_read" to 1L,
            "history_time_read" to 2L,
        )
        fixture.insert(
            "manga_sync",
            "_id" to 1L,
            "manga_id" to 1L,
            "sync_id" to 1,
            "remote_id" to 7L,
            "library_id" to null,
            "title" to "Track",
            "last_chapter_read" to 1.0,
            "total_chapters" to 5,
            "status" to 1,
            "score" to 2.0,
        )
        fixture.insert(
            "highlights",
            "_id" to 1L,
            "manga_id" to 1L,
            "chapter_id" to 1L,
            "start_offset" to 0,
            "end_offset" to 3,
            "text" to "h",
        )
        fixture.insert("merged_manga", "_id" to 1L, "merge_id" to 1L, "manga_id" to 2L)
        fixture.createSearchMetadata()
        fixture.insert(
            "search_metadata",
            "manga_id" to 1L,
            "uploader" to "u",
            "extra" to "{}",
            "indexed_extra" to "i",
            "extra_version" to 1,
        )
    }
}
