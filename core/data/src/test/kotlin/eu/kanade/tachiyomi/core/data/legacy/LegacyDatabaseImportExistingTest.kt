package eu.kanade.tachiyomi.core.data.legacy

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.data.SearchMetadataRepository
import eu.kanade.tachiyomi.core.data.WorkMetadata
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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

@OptIn(ExperimentalCoroutinesApi::class)
class LegacyDatabaseImportExistingTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `existing work and category with same identity are reported and left unchanged`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture -> seedLegacy(fixture) }
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val workKey = WorkKey(sourceId = 1L, path = "/w1")
                val categoryKey = CategoryKey(kind = MediaKind.MANGA, name = "Reading")

                library.restore(localState(workKey = workKey, categoryKey = categoryKey))
                val localSnapshot = library.fullSnapshot()
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)
                val result = legacy.importLibrary() as LegacyImportResult.Imported
                val report = result.report
                val snapshot = library.fullSnapshot()

                assertEquals(0, report.works)
                assertEquals(0, report.categories)
                assertEquals(0, report.chapters)
                assertEquals(0, report.history)
                assertEquals(0, report.tracks)
                assertEquals(0, report.highlights)
                assertEquals(0, report.mergedMembers)
                assertEquals(0, report.searchMetadata)
                assertEquals(localSnapshot, snapshot)
                assertEquals(
                    listOf(
                        "category MANGA:Reading" to "existing category already exists",
                        "work 1:/w1" to "existing work already exists",
                    ),
                    report.ignored.map { issue -> issue.location to issue.reason },
                )
                assertNull(SearchMetadataRepository(database, dispatcher).getSearchMetadata(workKey))
            }
        }

    @Test
    fun `new work keeps membership in existing category while category fields stay local`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture ->
                fixture.insert(
                    "categories",
                    "_id" to 1L,
                    "name" to "Reading",
                    "sort" to 7,
                    "flags" to 3,
                    "manga_order" to "n",
                    "tracker_status" to 4,
                    "update_interval" to 5,
                    "update_last_run" to 600L,
                    "date_added" to 700L,
                    "date_modified" to 800L,
                    "content_type" to 0,
                )
                fixture.insert(
                    "mangas",
                    "_id" to 1L,
                    "source" to 1L,
                    "url" to "/new",
                    "title" to "Legacy Work",
                    "favorite" to 1,
                    "content_type" to 0,
                )
                fixture.insert("mangas_categories", "_id" to 1L, "manga_id" to 1L, "category_id" to 1L)
            }

            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val categoryKey = CategoryKey(kind = MediaKind.MANGA, name = "Reading")
                val localCategory =
                    CategoryRecord(
                        name = "Reading",
                        kind = MediaKind.MANGA,
                        order = 1,
                        flags = 0,
                        mangaSort = 'a',
                        trackerStatus = 0,
                        updateInterval = 0,
                        dateAdded = 1L,
                        dateModified = 2L,
                        updateLastRun = 3L,
                    )

                library.restore(LibraryState(categories = listOf(localCategory)))
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)
                val report = (legacy.importLibrary() as LegacyImportResult.Imported).report
                val snapshot = library.fullSnapshot()
                val restored = snapshot.works.single()

                assertEquals(1, report.works)
                assertEquals(0, report.categories)
                assertEquals(listOf("existing category already exists"), report.ignored.map { issue -> issue.reason })
                assertEquals(listOf(localCategory), snapshot.categories)
                assertEquals(WorkKey(sourceId = 1L, path = "/new"), restored.work.key)
                assertEquals(listOf(categoryKey), restored.categoryKeys)
            }
        }

    @Test
    fun `new merge work does not link existing target member and reports conflict`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture ->
                seedMergeWithMember(
                    fixture = fixture,
                    memberTitle = "Legacy Member",
                    memberContentType = 0,
                )
            }

            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val mergeKey = WorkKey(sourceId = 1L, path = "/merge")
                val memberKey = WorkKey(sourceId = 1L, path = "/member")
                val localMember =
                    WorkRecord(
                        work =
                            Work(
                                key = memberKey,
                                title = "Local Member",
                                kind = MediaKind.MANGA,
                                isFavorite = false,
                            ),
                        metadata = WorkMetadata(author = "Local Author"),
                    )

                library.restore(LibraryState(works = listOf(localMember)))
                val before = library.fullSnapshot()
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)
                val report = (legacy.importLibrary() as LegacyImportResult.Imported).report
                val snapshot = library.fullSnapshot()

                assertEquals(1, report.works)
                assertEquals(0, report.mergedMembers)
                assertEquals(
                    listOf(
                        "work 1:/member" to "existing work already exists",
                        "work 1:/merge" to "merged member 1:/member already exists",
                    ),
                    report.ignored.map { issue -> issue.location to issue.reason },
                )
                assertEquals(before.works.single(), snapshot.works.single { record -> record.work.key == memberKey })
                assertEquals(setOf(memberKey, mergeKey), snapshot.works.map { record -> record.work.key }.toSet())
                assertTrue(
                    snapshot.works
                        .single { record -> record.work.key == mergeKey }
                        .mergedMembers
                        .isEmpty(),
                )
                assertTrue(MergeRepository(database, dispatcher).getMembers(mergeKey).isEmpty())
            }
        }

    @Test
    fun `new merge work does not link cross-kind member and reports conflict`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture ->
                seedMergeWithMember(
                    fixture = fixture,
                    memberTitle = "Novel Member",
                    memberContentType = 1,
                )
            }

            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val mergeKey = WorkKey(sourceId = 1L, path = "/merge")
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)
                val report = (legacy.importLibrary() as LegacyImportResult.Imported).report
                val snapshot = library.fullSnapshot()

                assertEquals(2, report.works)
                assertEquals(0, report.mergedMembers)
                assertEquals(
                    listOf(
                        "work 1:/merge" to
                            "merged member 1:/member kind NOVEL differs from merge kind MANGA",
                    ),
                    report.ignored.map { issue -> issue.location to issue.reason },
                )
                assertEquals(2, snapshot.works.size)
                assertTrue(snapshot.works.all { record -> record.mergedMembers.isEmpty() })
                assertTrue(MergeRepository(database, dispatcher).getMembers(mergeKey).isEmpty())
            }
        }

    private fun localState(
        workKey: WorkKey,
        categoryKey: CategoryKey,
    ): LibraryState =
        LibraryState(
            categories =
                listOf(
                    CategoryRecord(
                        name = "Reading",
                        kind = MediaKind.MANGA,
                        order = 1,
                        flags = 0,
                        mangaSort = 'a',
                        trackerStatus = 0,
                        updateInterval = 0,
                        dateAdded = 1L,
                        dateModified = 2L,
                        updateLastRun = 3L,
                    ),
                ),
            works =
                listOf(
                    WorkRecord(
                        work = Work(key = workKey, title = "Local Work", kind = MediaKind.MANGA, isFavorite = false),
                        metadata =
                            WorkMetadata(
                                author = "Local Author",
                                artist = "Local Artist",
                                description = "Local Desc",
                                genres = listOf("Local"),
                                status = 1,
                                thumbnailUrl = "local-thumb",
                                dateAdded = 10L,
                                chapterFlags = 1,
                                viewerFlags = 1,
                                lastUpdate = 10L,
                                isInitialized = false,
                                isTitleHidden = false,
                                filteredScanlators = "local-filter",
                                scanlatorPriority = "local-priority",
                                smartMergeMode = 1,
                                preferredTracker = 1,
                                updateStrategy = 1,
                                memo = """{"local":true}""",
                                isContentTypeLocked = false,
                            ),
                        categoryKeys = listOf(categoryKey),
                    ),
                ),
        )

    private fun seedLegacy(fixture: LegacyDatabaseFixture) {
        seedLegacyCategory(fixture)
        seedLegacyWork(fixture)
        seedLegacyRelations(fixture)
    }

    private fun seedMergeWithMember(
        fixture: LegacyDatabaseFixture,
        memberTitle: String,
        memberContentType: Int,
    ) {
        fixture.insert(
            "mangas",
            "_id" to 1L,
            "source" to 1L,
            "url" to "/merge",
            "title" to "Merge",
            "favorite" to 1,
            "content_type" to 0,
        )
        fixture.insert(
            "mangas",
            "_id" to 2L,
            "source" to 1L,
            "url" to "/member",
            "title" to memberTitle,
            "content_type" to memberContentType,
        )
        fixture.insert("merged_manga", "_id" to 1L, "merge_id" to 1L, "manga_id" to 2L)
    }

    private fun seedLegacyCategory(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "categories",
            "_id" to 1L,
            "name" to "Reading",
            "sort" to 7,
            "flags" to 3,
            "manga_order" to "n",
            "tracker_status" to 4,
            "update_interval" to 5,
            "update_last_run" to 600L,
            "date_added" to 700L,
            "date_modified" to 800L,
            "content_type" to 0,
        )
    }

    private fun seedLegacyWork(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "mangas",
            "_id" to 1L,
            "source" to 1L,
            "url" to "/w1",
            "artist" to "Legacy Artist",
            "author" to "Legacy Author",
            "description" to "Legacy Desc",
            "genre" to "Action, Drama",
            "title" to "Legacy Work",
            "status" to 2,
            "thumbnail_url" to "https://legacy/thumb",
            "favorite" to 1,
            "last_update" to 1000L,
            "initialized" to 1,
            "viewer" to 3,
            "hideTitle" to 1,
            "chapter_flags" to 5,
            "date_added" to 2000L,
            "filtered_scanlators" to "bad1,bad2",
            "scanlator_priority" to """["p"]""",
            "smart_merge_mode" to 2,
            "preferred_tracker" to 3,
            "update_strategy" to 4,
            "memo" to """{"legacy":true}""",
            "content_type" to 0,
            "content_type_locked" to 1,
        )
    }

    private fun seedLegacyRelations(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "chapters",
            "_id" to 1L,
            "manga_id" to 1L,
            "url" to "/c1",
            "name" to "Chapter 1",
            "scanlator" to "Scans",
            "read" to 1,
            "bookmark" to 1,
            "last_page_read" to 4,
            "pages_left" to 2,
            "chapter_number" to 1.5,
            "source_order" to 1L,
            "date_fetch" to 3L,
            "date_upload" to 4L,
            "memo" to "{}",
            "bookmark_color" to 2,
            "blacklisted" to 1,
        )
        fixture.insert("mangas_categories", "_id" to 1L, "manga_id" to 1L, "category_id" to 1L)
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
