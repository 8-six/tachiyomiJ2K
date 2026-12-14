package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryBackupValidationTest {
    @Test
    fun `invalid entries are reported and skipped while valid entries are restored`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val backup = LibraryBackup(library, dispatcher)
                val report = backup.restoreWithReport(BackupFixtures.stream(mixedBackup())).getOrThrow()

                assertEquals(2, report.restoredWorks)
                assertEquals(2, report.restoredCategories)
                assertEquals(2, report.restoredChapters)
                assertEquals(1, report.restoredHistoryEntries)
                assertEquals(1, report.restoredTracks)
                assertEquals(14, report.ignored.size)
                val reasons = report.ignored.map { it.reason }

                assertTrue("empty category name" in reasons)
                assertTrue("unknown content type 9" in reasons)
                assertTrue("duplicate category" in reasons)
                assertTrue("empty work url" in reasons)
                assertTrue("unknown content type 7" in reasons)
                assertTrue("duplicate work" in reasons)
                assertTrue("empty chapter url" in reasons)
                assertTrue("negative chapter position" in reasons)
                assertTrue("duplicate chapter" in reasons)
                assertTrue("unknown category order 99" in reasons)
                assertTrue("empty history url" in reasons)
                assertTrue("negative history value" in reasons)
                assertTrue("negative tracking value" in reasons)
                assertTrue("duplicate tracking service" in reasons)

                val state = library.fullSnapshot()
                val manga = state.works.first { it.work.kind == MediaKind.MANGA }
                val novel = state.works.first { it.work.kind == MediaKind.NOVEL }

                assertEquals(listOf(CategoryKey(MediaKind.MANGA, "Reading")), manga.categoryKeys)
                assertEquals(listOf(CategoryKey(MediaKind.NOVEL, "Novels")), novel.categoryKeys)
                assertEquals("Author", manga.metadata.author)
                assertEquals("Artist", manga.metadata.artist)
                assertEquals("Description", manga.metadata.description)
                assertEquals(listOf("Action"), manga.metadata.genres)
                assertEquals(2, manga.metadata.status)
                assertEquals("https://example.test/cover", manga.metadata.thumbnailUrl)
                assertEquals(1234L, manga.metadata.dateAdded)
                assertEquals(4, manga.metadata.chapterFlags)
                assertEquals(3, manga.metadata.viewerFlags)
                val chapter = manga.chapters.single()

                assertEquals("/m/c1", chapter.path)
                assertEquals(ReadingPosition.Page(2), chapter.position)
                assertTrue(chapter.isRead)
                assertTrue(chapter.isBookmarked)
                val history = manga.history.single()

                assertEquals("/m/c1", history.chapterPath)
                assertEquals(150L, history.lastRead)
                assertEquals(20L, history.readDuration)
                val track = manga.tracking.single()

                assertEquals(1, track.syncId)
                assertEquals(9L, track.mediaId)
                assertEquals(ReadingPosition.Text(300), novel.chapters.single().position)
            }
        }

    @Test
    fun `a backup work with another kind than the stored work is ignored and reported`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val backup = LibraryBackup(library, dispatcher)

                library.restore(conflictSeed())
                val before = library.fullSnapshot()
                val payload =
                    LegacyBackup(
                        entries =
                            listOf(
                                LegacyWork(
                                    source = 10,
                                    url = "/m",
                                    title = "Manga conflict",
                                    chapters =
                                        listOf(
                                            LegacyChapter(url = "/m/c1", name = "Manga chapter", position = 2),
                                        ),
                                    contentType = 0,
                                ),
                            ),
                    )
                val report = backup.restoreWithReport(BackupFixtures.stream(payload)).getOrThrow()

                assertEquals(0, report.restoredWorks)
                assertEquals(1, report.ignored.size)
                assertEquals("work 10:/m", report.ignored.single().location)
                assertTrue(
                    report.ignored
                        .single()
                        .reason
                        .contains("existing kind NOVEL differs"),
                )
                assertEquals(before, library.fullSnapshot())
            }
        }

    private fun conflictSeed(): LibraryState =
        LibraryState(
            categories = listOf(CategoryRecord(name = "Keep", kind = MediaKind.NOVEL, order = 1)),
            works =
                listOf(
                    WorkRecord(
                        work =
                            Work(
                                key = WorkKey(sourceId = 10, path = "/m"),
                                title = "Existing novel",
                                kind = MediaKind.NOVEL,
                                isFavorite = true,
                            ),
                        chapters =
                            listOf(
                                Chapter(
                                    path = "/m/c1",
                                    title = "Novel chapter",
                                    sourceOrder = 1,
                                    position = ReadingPosition.Text(5),
                                    isRead = false,
                                    isBookmarked = false,
                                ),
                            ),
                    ),
                ),
        )

    private fun mixedBackup(): LegacyBackup =
        LegacyBackup(
            categories =
                listOf(
                    LegacyCategory(name = "Reading", order = 1, contentType = 0),
                    LegacyCategory(name = " ", order = 1, contentType = 0),
                    LegacyCategory(name = "Bad", order = 2, contentType = 9),
                    LegacyCategory(name = "Reading", order = 1, contentType = 0),
                    LegacyCategory(name = "Novels", order = 1, contentType = 1),
                ),
            entries = listOf(mixedMangaWork()) + invalidWorks() + mixedNovelWork(),
        )

    private fun mixedMangaWork(): LegacyWork =
        LegacyWork(
            source = 10,
            url = "/m",
            title = "M",
            artist = "Artist",
            author = "Author",
            description = "Description",
            genre = listOf("Action"),
            status = 2,
            thumbnailUrl = "https://example.test/cover",
            dateAdded = 1234,
            viewer = 3,
            chapters = mixedChapters(),
            categories = listOf(1, 99),
            tracking = mixedTracking(),
            favorite = true,
            chapterFlags = 4,
            viewerFlags = 3,
            history = mixedHistory(),
            contentType = 0,
        )

    private fun mixedChapters(): List<LegacyChapter> =
        listOf(
            LegacyChapter(url = "/m/c1", name = "C1", read = true, bookmarked = true, position = 2, sourceOrder = 1),
            LegacyChapter(url = " ", name = "Bad", position = 1, sourceOrder = 2),
            LegacyChapter(url = "/m/c2", name = "Bad", position = -1, sourceOrder = 3),
            LegacyChapter(url = "/m/c1", name = "Duplicate", position = 5, sourceOrder = 4),
        )

    private fun mixedTracking(): List<LegacyTracking> =
        listOf(
            LegacyTracking(syncId = 1, libraryId = 10, mediaId = 9, lastChapterRead = 1f, totalChapters = 5),
            LegacyTracking(syncId = 2, libraryId = 20, mediaId = 8, lastChapterRead = -1f),
            LegacyTracking(syncId = 1, libraryId = 30, mediaId = 7),
        )

    private fun mixedHistory(): List<LegacyHistory> =
        listOf(
            LegacyHistory(url = "/m/c1", lastRead = 100, readDuration = 20),
            LegacyHistory(url = "/m/c1", lastRead = 150, readDuration = 10),
            LegacyHistory(url = " ", lastRead = 1, readDuration = 1),
            LegacyHistory(url = "/m/c2", lastRead = -1, readDuration = 1),
        )

    private fun invalidWorks(): List<LegacyWork> =
        listOf(
            LegacyWork(source = 11, url = " ", title = "No url"),
            LegacyWork(source = 12, url = "/bad", title = "Bad kind", contentType = 7),
            LegacyWork(source = 10, url = "/m", title = "Duplicate", contentType = 0),
        )

    private fun mixedNovelWork(): LegacyWork =
        LegacyWork(
            source = 20,
            url = "/n",
            title = "N",
            chapters =
                listOf(
                    LegacyChapter(
                        url = "/n/c1",
                        name = "NC",
                        position = 300,
                        sourceOrder = 1,
                    ),
                ),
            categories = listOf(1),
            contentType = 1,
        )
}
