package eu.kanade.tachiyomi.core.data.legacy

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

@OptIn(ExperimentalCoroutinesApi::class)
class LegacyDatabaseImportOrderTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `v30 import maps manual order positions and ignores unknown repeated and outside ids`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture ->
                fixture.insert(
                    "categories",
                    "_id" to 10L,
                    "name" to "Reading",
                    "manga_order" to "200/999/200/100/300",
                    "content_type" to 0,
                )
                fixture.insert(
                    "categories",
                    "_id" to 11L,
                    "name" to "Later",
                    "manga_order" to "t",
                    "content_type" to 0,
                )
                seedV30Works(fixture)
                fixture.insert("mangas_categories", "_id" to 1L, "manga_id" to 100L, "category_id" to 10L)
                fixture.insert("mangas_categories", "_id" to 2L, "manga_id" to 200L, "category_id" to 10L)
                fixture.insert("mangas_categories", "_id" to 3L, "manga_id" to 300L, "category_id" to 11L)
            }

            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)

                val report = (legacy.importLibrary() as LegacyImportResult.Imported).report
                val snapshot = library.fullSnapshot()

                assertEquals(emptyList<String>(), report.ignored.map { issue -> issue.reason })
                assertV30Categories(snapshot)
                assertV30Positions(snapshot)
            }
        }

    @Test
    fun `v29 import maps manual order positions`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 29).use { fixture ->
                fixture.insert(
                    "categories",
                    "_id" to 1L,
                    "name" to "Manga Cat",
                    "manga_order" to "10/999/10",
                )
                fixture.insert(
                    "categories",
                    "_id" to 2L,
                    "name" to "Sorted",
                    "manga_order" to "a",
                )
                fixture.insert(
                    "mangas",
                    "_id" to 10L,
                    "source" to 5L,
                    "url" to "/v29/manga",
                    "title" to "Legacy 29",
                    "favorite" to 1,
                )
                fixture.insert("mangas_categories", "_id" to 1L, "manga_id" to 10L, "category_id" to 1L)
            }

            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)

                val report = (legacy.importLibrary() as LegacyImportResult.Imported).report
                val snapshot = library.fullSnapshot()
                val manualKey = CategoryKey(kind = MediaKind.MANGA, name = "Manga Cat")
                val work = snapshot.works.single()

                assertEquals(emptyList<String>(), report.ignored.map { issue -> issue.reason })
                assertNull(snapshot.categories.single { it.name == "Manga Cat" }.mangaSort)
                assertEquals('a', snapshot.categories.single { it.name == "Sorted" }.mangaSort)
                assertEquals(mapOf(manualKey to 0), work.categoryPositions)
            }
        }

    @Test
    fun `v30 import into existing manual category appends imported positions after existing works`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture ->
                fixture.insert(
                    "categories",
                    "_id" to 10L,
                    "name" to "Reading",
                    "manga_order" to "200/100",
                    "content_type" to 0,
                )
                seedV30Works(fixture)
                fixture.insert("mangas_categories", "_id" to 1L, "manga_id" to 100L, "category_id" to 10L)
                fixture.insert("mangas_categories", "_id" to 2L, "manga_id" to 200L, "category_id" to 10L)
            }

            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val reading = CategoryKey(kind = MediaKind.MANGA, name = "Reading")
                val first = WorkKey(1L, "/existing-one")
                val second = WorkKey(1L, "/existing-two")
                val legacyTwo = WorkKey(1L, "/two")
                val legacyOne = WorkKey(1L, "/one")

                library.restore(
                    existingState(
                        categoryKey = reading,
                        mangaSort = null,
                        positions = listOf(first to 0, second to 1),
                    ),
                )
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)

                legacy.importLibrary()
                val snapshot = library.fullSnapshot()
                val byKey = snapshot.works.associateBy { record -> record.work.key }

                assertEquals(listOf(first, second, legacyTwo, legacyOne), orderedWorkKeys(snapshot, reading))
                assertEquals(mapOf(reading to 0), byKey.getValue(first).categoryPositions)
                assertEquals(mapOf(reading to 1), byKey.getValue(second).categoryPositions)
                assertEquals(mapOf(reading to 2), byKey.getValue(legacyTwo).categoryPositions)
                assertEquals(mapOf(reading to 3), byKey.getValue(legacyOne).categoryPositions)
            }
        }

    @Test
    fun `v30 import into existing manual category without positions starts at zero`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture ->
                fixture.insert(
                    "categories",
                    "_id" to 10L,
                    "name" to "Reading",
                    "manga_order" to "200/100",
                    "content_type" to 0,
                )
                seedV30Works(fixture)
                fixture.insert("mangas_categories", "_id" to 1L, "manga_id" to 100L, "category_id" to 10L)
                fixture.insert("mangas_categories", "_id" to 2L, "manga_id" to 200L, "category_id" to 10L)
            }

            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val reading = CategoryKey(kind = MediaKind.MANGA, name = "Reading")
                val legacyOne = WorkKey(1L, "/one")
                val legacyTwo = WorkKey(1L, "/two")

                library.restore(
                    LibraryState(
                        categories =
                            listOf(
                                CategoryRecord(
                                    name = reading.name,
                                    kind = reading.kind,
                                    mangaSort = null,
                                ),
                            ),
                    ),
                )
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)

                legacy.importLibrary()
                val snapshot = library.fullSnapshot()
                val byKey = snapshot.works.associateBy { record -> record.work.key }

                assertEquals(listOf(legacyTwo, legacyOne), orderedWorkKeys(snapshot, reading))
                assertEquals(mapOf(reading to 0), byKey.getValue(legacyTwo).categoryPositions)
                assertEquals(mapOf(reading to 1), byKey.getValue(legacyOne).categoryPositions)
            }
        }

    @Test
    fun `v30 import into existing sorted category leaves new associations without positions`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture ->
                fixture.insert(
                    "categories",
                    "_id" to 10L,
                    "name" to "Reading",
                    "manga_order" to "200/100",
                    "content_type" to 0,
                )
                seedV30Works(fixture)
                fixture.insert("mangas_categories", "_id" to 1L, "manga_id" to 100L, "category_id" to 10L)
                fixture.insert("mangas_categories", "_id" to 2L, "manga_id" to 200L, "category_id" to 10L)
            }

            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val reading = CategoryKey(kind = MediaKind.MANGA, name = "Reading")
                val existing = WorkKey(1L, "/existing-one")
                val legacyOne = WorkKey(1L, "/one")
                val legacyTwo = WorkKey(1L, "/two")

                library.restore(
                    existingState(
                        categoryKey = reading,
                        mangaSort = 'a',
                        positions = listOf(existing to 5),
                    ),
                )
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)

                legacy.importLibrary()
                val snapshot = library.fullSnapshot()
                val byKey = snapshot.works.associateBy { record -> record.work.key }

                assertEquals('a', snapshot.categories.single { it.name == "Reading" }.mangaSort)
                assertEquals(mapOf(reading to 5), byKey.getValue(existing).categoryPositions)
                assertEquals(emptyMap<CategoryKey, Int>(), byKey.getValue(legacyOne).categoryPositions)
                assertEquals(emptyMap<CategoryKey, Int>(), byKey.getValue(legacyTwo).categoryPositions)
                assertEquals(listOf(reading), byKey.getValue(legacyOne).categoryKeys)
                assertEquals(listOf(reading), byKey.getValue(legacyTwo).categoryKeys)
            }
        }

    @Test
    fun `v30 import uses last repeated id and compacts positions`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture ->
                fixture.insert(
                    "categories",
                    "_id" to 10L,
                    "name" to "Reading",
                    "manga_order" to "100/200/100",
                    "content_type" to 0,
                )
                seedV30Works(fixture)
                fixture.insert("mangas_categories", "_id" to 1L, "manga_id" to 100L, "category_id" to 10L)
                fixture.insert("mangas_categories", "_id" to 2L, "manga_id" to 200L, "category_id" to 10L)
            }

            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)
                val reading = CategoryKey(kind = MediaKind.MANGA, name = "Reading")

                legacy.importLibrary()
                val snapshot = library.fullSnapshot()
                val byKey = snapshot.works.associateBy { record -> record.work.key }

                assertEquals(mapOf(reading to 0), byKey.getValue(WorkKey(1L, "/two")).categoryPositions)
                assertEquals(mapOf(reading to 1), byKey.getValue(WorkKey(1L, "/one")).categoryPositions)
                assertEquals(
                    listOf(WorkKey(1L, "/two"), WorkKey(1L, "/one")),
                    orderedWorkKeys(snapshot, reading),
                )
            }
        }

    private fun existingState(
        categoryKey: CategoryKey,
        mangaSort: Char?,
        positions: List<Pair<WorkKey, Int?>>,
    ): LibraryState =
        LibraryState(
            categories =
                listOf(
                    CategoryRecord(
                        name = categoryKey.name,
                        kind = categoryKey.kind,
                        mangaSort = mangaSort,
                    ),
                ),
            works =
                positions.mapIndexed { index, (key, position) ->
                    WorkRecord(
                        work =
                            Work(
                                key = key,
                                title = "Existing $index",
                                kind = categoryKey.kind,
                                isFavorite = true,
                            ),
                        categoryKeys = listOf(categoryKey),
                        categoryPositions = position?.let { mapOf(categoryKey to it) }.orEmpty(),
                    )
                },
        )

    private fun orderedWorkKeys(
        snapshot: LibraryState,
        categoryKey: CategoryKey,
    ): List<WorkKey> {
        val ordered =
            snapshot.works
                .asSequence()
                .filter { record -> categoryKey in record.categoryKeys }
                .sortedWith(
                    compareBy<WorkRecord> { record -> record.categoryPositions[categoryKey] == null }
                        .thenBy { record -> record.categoryPositions[categoryKey] },
                )

        return ordered.map { record -> record.work.key }.toList()
    }

    private fun seedV30Works(fixture: LegacyDatabaseFixture) {
        for ((id, path, title) in listOf(
            Triple(first = 100L, second = "/one", third = "One"),
            Triple(first = 200L, second = "/two", third = "Two"),
            Triple(first = 300L, second = "/three", third = "Three"),
        )) {
            fixture.insert(
                "mangas",
                "_id" to id,
                "source" to 1L,
                "url" to path,
                "title" to title,
                "favorite" to 1,
                "content_type" to 0,
            )
        }
    }

    private fun assertV30Categories(snapshot: LibraryState) {
        val byName = snapshot.categories.associateBy { category -> category.name }

        assertNull(byName.getValue("Reading").mangaSort)
        assertEquals('t', byName.getValue("Later").mangaSort)
    }

    private fun assertV30Positions(snapshot: LibraryState) {
        val reading = CategoryKey(kind = MediaKind.MANGA, name = "Reading")
        val later = CategoryKey(kind = MediaKind.MANGA, name = "Later")
        val works = snapshot.works.associateBy { record -> record.work.key }

        assertEquals(mapOf(reading to 0), works.getValue(WorkKey(1L, "/two")).categoryPositions)
        assertEquals(mapOf(reading to 1), works.getValue(WorkKey(1L, "/one")).categoryPositions)
        assertEquals(emptyMap<CategoryKey, Int>(), works.getValue(WorkKey(1L, "/three")).categoryPositions)
        assertEquals(listOf(later), works.getValue(WorkKey(1L, "/three")).categoryKeys)
        assertEquals(listOf(WorkKey(1L, "/two"), WorkKey(1L, "/one")), orderedWorkKeys(snapshot, reading))
    }
}
